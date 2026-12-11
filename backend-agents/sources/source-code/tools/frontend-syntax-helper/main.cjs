#!/usr/bin/env node

const { createHash } = require('node:crypto')
const fs = require('node:fs')
const path = require('node:path')
const parser = require('vue-eslint-parser')
const eslintScope = require('eslint-scope')
const visitorKeys = require('eslint-visitor-keys').KEYS

const REQUEST_SCHEMA = 'frontend-syntax-request-v1'
const RESPONSE_SCHEMA = 'frontend-syntax-v1'
const PROJECTION_REQUEST_SCHEMA = 'frontend-source-projection-request-v1'
const PROJECTION_RESPONSE_SCHEMA = 'frontend-source-projection-v1'
const PROJECTION_OPERATION = 'PROJECT_SOURCE'
const SUPPORTED_EXTENSIONS = new Set(['.vue', '.js'])

function sourceHash(sourceText) {
  return createHash('sha256').update(sourceText, 'utf8').digest('hex')
}

function sourceRange(node) {
  if (!node || !Array.isArray(node.range) || node.range.length !== 2) {
    throw new Error('parser node omitted a source range')
  }
  return {
    startOffsetUtf16: node.range[0],
    lengthUtf16: node.range[1] - node.range[0],
  }
}

function sourceTextAt(file, node) {
  return file.sourceText.slice(node.range[0], node.range[1])
}

function fileFallbackUnit(file) {
  return { range: [0, file.sourceText.length] }
}

function parseFile(file) {
  const parsed = parser.parseForESLint(file.sourceText, {
    sourceType: 'module',
    ecmaVersion: 'latest',
    filePath: file.path,
    eslintScopeManager: true,
    ecmaFeatures: {
      jsx: true,
    },
    vueFeatures: {
      filter: true,
      interpolationAsNonHTML: false,
    },
  })
  try {
    const scopes = parsed.scopeManager ?? eslintScope.analyze(parsed.ast, {
      sourceType: 'module', ecmaVersion: 2022, childVisitorKeys: visitorKeys,
    })
    file.references = new WeakMap()
    for (const scope of scopes.scopes) {
      for (const reference of scope.references) file.references.set(reference.identifier, reference)
    }
    file.moduleVariables = new Map(
      (scopes.scopes.find((scope) => scope.type === 'module')?.variables ?? [])
        .map((variable) => [variable.name, variable]),
    )
  } catch {
    file.scopeUnavailable = true
    file.references = new WeakMap()
    file.moduleVariables = new Map()
  }
  return parsed.ast
}

function stableVariable(variable) {
  return variable && variable.references.every((reference) => !reference.isWrite() || reference.init)
}

function importedBinding(file, identifier) {
  if (identifier?.type !== 'Identifier') return null
  const variable = file.references?.get(identifier)?.resolved
  if (!stableVariable(variable) || variable.defs.length !== 1 || variable.defs[0].type !== 'ImportBinding') return null
  return file.imports.get(variable.name) ?? null
}

function exportedLocalName(file, exportedName) {
  for (const statement of file.ast.body) {
    if (statement.type === 'ExportDefaultDeclaration' && exportedName === 'default') {
      return statement.declaration.type === 'Identifier' ? statement.declaration.name : null
    }
    if (statement.type !== 'ExportNamedDeclaration') continue
    const declaration = statement.declaration
    if (declaration?.type === 'FunctionDeclaration' && declaration.id?.name === exportedName) return exportedName
    if (declaration?.type === 'VariableDeclaration'
      && declaration.declarations.some((entry) => entry.id.type === 'Identifier' && entry.id.name === exportedName)) return exportedName
    const specifier = statement.specifiers?.find((entry) => (entry.exported.name ?? entry.exported.value) === exportedName)
    if (specifier?.local?.type === 'Identifier') return specifier.local.name
  }
  return null
}

function plainConfiguration(object) {
  return object?.type === 'ObjectExpression'
    && object.properties.every((property) => property.type === 'Property' && !property.computed && property.kind === 'init')
    && new Set(object.properties.map(propertyName)).size === object.properties.length
}

function walkAll(root, predicate, { skipNestedFunctions = false } = {}) {
  const matches = []
  const pending = [{ node: root, root: true }]
  const seen = new WeakSet()
  while (pending.length > 0) {
    const { node, root: isRoot } = pending.pop()
    if (!node || typeof node !== 'object' || seen.has(node)) continue
    seen.add(node)
    if (predicate(node)) matches.push(node)
    if (
      skipNestedFunctions &&
      !isRoot &&
      (node.type === 'FunctionDeclaration' ||
        node.type === 'FunctionExpression' ||
        node.type === 'ArrowFunctionExpression')
    ) {
      continue
    }
    for (const [key, value] of Object.entries(node)) {
      if (key === 'parent' || key === 'tokens' || key === 'comments') continue
      if (Array.isArray(value)) {
        for (const entry of value) pending.push({ node: entry, root: false })
      } else if (value && typeof value === 'object') {
        pending.push({ node: value, root: false })
      }
    }
  }
  return matches
}

function callsInFunction(functionNode) {
  return walkAll(
    functionNode.body,
    (node) => node.type === 'CallExpression',
    { skipNestedFunctions: true },
  )
}

function propertyName(property) {
  if (!property || property.type !== 'Property') return null
  if (property.key.type === 'Identifier') return property.key.name
  if (property.key.type === 'Literal' && typeof property.key.value === 'string') return property.key.value
  return null
}

function propertyNamed(object, name) {
  if (!object || object.type !== 'ObjectExpression') return null
  return object.properties.find((property) => propertyName(property) === name) || null
}

function literalString(node) {
  return node && node.type === 'Literal' && typeof node.value === 'string' ? node.value : null
}

function memberPath(node) {
  if (!node) return null
  if (node.type === 'ThisExpression') return 'this'
  if (node.type === 'Identifier') return node.name
  if (node.type !== 'MemberExpression') return null
  const object = memberPath(node.object)
  if (!object) return null
  if (!node.computed && node.property.type === 'Identifier') return `${object}.${node.property.name}`
  if (node.computed && node.property.type === 'Literal' && typeof node.property.value === 'string') {
    return `${object}.${node.property.value}`
  }
  return null
}

function defaultExportObject(file) {
  const declaration = file.ast.body.find((node) => node.type === 'ExportDefaultDeclaration')
  return declaration?.declaration?.type === 'ObjectExpression' ? declaration.declaration : null
}

function methodsOf(options) {
  const methods = propertyNamed(options, 'methods')
  if (!methods || methods.value.type !== 'ObjectExpression') return new Map()
  return new Map(
    methods.value.properties
      .map((property) => [propertyName(property), property.value])
      .filter(([name, value]) => name && value && value.body),
  )
}

function staticDataListUrl(options) {
  const data = propertyNamed(options, 'data')
  if (!data || !data.value || !data.value.body) return null
  const returns = walkAll(data.value.body, (node) => node.type === 'ReturnStatement', {
    skipNestedFunctions: true,
  })
  if (returns.length !== 1 || returns[0].argument?.type !== 'ObjectExpression') return null
  const url = propertyNamed(returns[0].argument, 'url')
  const list = url && propertyNamed(url.value, 'list')
  return list ? literalString(list.value) : null
}

function normalizedComponentTag(name) {
  return name
    .replace(/([a-z0-9])([A-Z])/g, '$1-$2')
    .replace(/_/g, '-')
    .toLowerCase()
}

function selected(filePath, roots) {
  return roots.some((root) => filePath === root || filePath.startsWith(`${root}/`))
}

function supported(filePath) {
  return SUPPORTED_EXTENSIONS.has(path.posix.extname(filePath))
}

function resolveModulePath(importer, specifier, aliases, filesByPath) {
  let candidate
  if (specifier.startsWith('.')) {
    candidate = path.posix.normalize(path.posix.join(path.posix.dirname(importer.path), specifier))
  } else {
    const alias = Object.keys(aliases)
      .filter((name) =>
        name.endsWith('/')
          ? specifier.startsWith(name)
          : specifier === name || specifier.startsWith(`${name}/`),
      )
      .sort((left, right) => right.length - left.length)[0]
    if (!alias || typeof aliases[alias] !== 'string') return null
    candidate = path.posix.normalize(`${aliases[alias]}${specifier.slice(alias.length)}`)
  }
  const candidates = [candidate]
  if (!path.posix.extname(candidate)) candidates.push(`${candidate}.vue`, `${candidate}.js`)
  const matches = candidates.filter((filePath) => filesByPath.has(filePath))
  return matches.length === 1 ? matches[0] : null
}

function importsFor(file, aliases, filesByPath) {
  const imports = new Map()
  for (const node of file.ast.body) {
    if (node.type !== 'ImportDeclaration' || typeof node.source.value !== 'string') continue
    const targetPath = resolveModulePath(file, node.source.value, aliases, filesByPath)
    for (const specifier of node.specifiers) {
      const importedName =
        specifier.type === 'ImportDefaultSpecifier'
          ? 'default'
          : specifier.type === 'ImportSpecifier'
            ? specifier.imported.name ?? specifier.imported.value
            : null
      if (importedName) imports.set(specifier.local.name, { importedName, targetPath, sourceSpecifier: node.source.value })
    }
  }
  return imports
}

function localDeclaration(file, name) {
  for (const outer of file.ast.body) {
    const statement = outer.type === 'ExportNamedDeclaration' ? outer.declaration : outer
    if (!statement) continue
    if (statement.type === 'FunctionDeclaration' && statement.id?.name === name) return statement
    if (statement.type === 'VariableDeclaration') {
      const declarator = statement.declarations.find(
        (entry) => entry.id.type === 'Identifier' && entry.id.name === name,
      )
      if (declarator) return declarator.init
    }
  }
  return null
}

function localDeclarationStatement(file, name) {
  for (const outer of file.ast.body) {
    const statement = outer.type === 'ExportNamedDeclaration' ? outer.declaration : outer
    if (!statement) continue
    if (statement.type !== 'VariableDeclaration') continue
    if (statement.declarations.some((entry) => entry.id.type === 'Identifier' && entry.id.name === name)) {
      return outer
    }
  }
  return null
}

function declaredExport(file, exportedName) {
  if (!file.ast) return null
  for (const statement of file.ast.body) {
    if (statement.type === 'ExportDefaultDeclaration' && exportedName === 'default') {
      return statement.declaration
    }
    if (statement.type !== 'ExportNamedDeclaration') continue
    if (statement.declaration?.type === 'FunctionDeclaration' && statement.declaration.id?.name === exportedName) {
      return statement.declaration
    }
    if (statement.declaration?.type === 'VariableDeclaration') {
      const declarator = statement.declaration.declarations.find(
        (entry) => entry.id.type === 'Identifier' && entry.id.name === exportedName,
      )
      if (declarator) return declarator.init
    }
    const specifier = statement.specifiers?.find(
      (entry) => (entry.exported.name ?? entry.exported.value) === exportedName,
    )
    if (specifier) return localDeclaration(file, specifier.local.name)
  }
  return null
}

function componentChildren(file, filesByPath) {
  const options = defaultExportObject(file)
  const components = propertyNamed(options, 'components')
  if (!components || components.value.type !== 'ObjectExpression' || !file.ast.templateBody) return []
  const registered = new Map()
  for (const property of components.value.properties) {
    const componentName = propertyName(property)
    const localName = property.value?.type === 'Identifier' ? property.value.name : null
    const imported = localName && file.imports.get(localName)
    if (!componentName || !imported?.targetPath) continue
    const child = filesByPath.get(imported.targetPath)
    if (!child || declaredExport(child, imported.importedName)?.type !== 'ObjectExpression') continue
    registered.set(normalizedComponentTag(componentName), child)
  }
  const uses = []
  for (const element of walkAll(file.ast.templateBody, (node) => node.type === 'VElement')) {
    const child = registered.get(normalizedComponentTag(element.rawName ?? element.name ?? ''))
    if (!child) continue
    const refAttribute = element.startTag?.attributes?.find(
      (attribute) =>
        attribute.type === 'VAttribute' &&
        (attribute.key.name === 'ref' || attribute.key.name?.name === 'ref'),
    )
    const ref = refAttribute?.value?.value
    if (typeof ref === 'string' && ref.length > 0) uses.push({ ref, child })
  }
  return uses
}

function mixinMethodTarget(componentFile, methodName, filesByPath) {
  const options = defaultExportObject(componentFile)
  const mixins = propertyNamed(options, 'mixins')
  if (!mixins || mixins.value.type !== 'ArrayExpression') return null
  const candidates = []
  for (const entry of mixins.value.elements) {
    if (entry?.type !== 'Identifier') continue
    const imported = componentFile.imports.get(entry.name)
    if (!imported?.targetPath) continue
    const mixinFile = filesByPath.get(imported.targetPath)
    const mixinOptions = mixinFile && declaredExport(mixinFile, imported.importedName)
    const method = mixinOptions?.type === 'ObjectExpression' ? methodsOf(mixinOptions).get(methodName) : null
    if (method) candidates.push({ mixinFile, method, methodName })
  }
  return candidates.length === 1 ? candidates[0] : null
}

function axiosBaseUrl(requestFile, exportedAxiosName) {
  const localServiceName = exportedLocalName(requestFile, exportedAxiosName)
  if (!localServiceName || !stableVariable(requestFile.moduleVariables.get(localServiceName))) return null
  const service = localDeclaration(requestFile, localServiceName)
  const serviceDeclaration = localDeclarationStatement(requestFile, localServiceName)
  if (service?.type !== 'CallExpression' || service.callee.type !== 'MemberExpression'
    || service.callee.computed || service.callee.property.name !== 'create') return null
  const factory = importedBinding(requestFile, service.callee.object)
  if (factory?.sourceSpecifier !== 'axios' || factory.importedName !== 'default' || factory.targetPath) return null
  const configuration = service.arguments[0]
  if (!plainConfiguration(configuration)) return null
  const baseURL = configuration && propertyNamed(configuration, 'baseURL')
  if (!baseURL) return null
  if (baseURL.value.type !== 'Identifier') {
    return {
      baseUrlExpression: sourceTextAt(requestFile, baseURL.value),
      baseUrlStaticFallback: null,
      call: service,
      sourceUnit: serviceDeclaration ?? fileFallbackUnit(requestFile),
      sourceUnitKind: serviceDeclaration ? 'STATIC_DECLARATION' : 'FILE_FALLBACK',
    }
  }
  const baseBinding = requestFile.references?.get(baseURL.value)?.resolved
  if (baseBinding?.defs.length !== 1 || baseBinding.defs[0].type !== 'Variable'
    || !stableVariable(baseBinding)) return null
  const declaration = localDeclaration(requestFile, baseURL.value.name)
  if (declaration?.type === 'LogicalExpression' && declaration.operator === '||') {
    const fallback = literalString(declaration.right)
    if (fallback !== null) {
      return {
        baseUrlExpression: sourceTextAt(requestFile, declaration.left),
        baseUrlStaticFallback: fallback,
        call: service,
        sourceUnit: serviceDeclaration ?? fileFallbackUnit(requestFile),
        sourceUnitKind: serviceDeclaration ? 'STATIC_DECLARATION' : 'FILE_FALLBACK',
      }
    }
  }
  return {
    baseUrlExpression: sourceTextAt(requestFile, declaration ?? baseURL.value),
    baseUrlStaticFallback: null,
    call: service,
    sourceUnit: serviceDeclaration ?? fileFallbackUnit(requestFile),
    sourceUnitKind: serviceDeclaration ? 'STATIC_DECLARATION' : 'FILE_FALLBACK',
  }
}

function resolveStaticRequestPipeline(mixinFile, mixinMethod, filesByPath) {
  const candidates = []
  for (const call of callsInFunction(mixinMethod)) {
    if (call.arguments.length < 1 || memberPath(call.arguments[0]) !== 'this.url.list') continue
    const imported = importedBinding(mixinFile, call.callee)
    if (!imported?.targetPath) continue
    const manageFile = filesByPath.get(imported.targetPath)
    const wrapperFunction = manageFile && declaredExport(manageFile, imported.importedName)
    const localName = manageFile && exportedLocalName(manageFile, imported.importedName)
    if (!manageFile || !wrapperFunction?.params || wrapperFunction.params[0]?.type !== 'Identifier'
      || !localName || !stableVariable(manageFile.moduleVariables.get(localName))) continue
    for (const axiosCall of callsInFunction(wrapperFunction)) {
      const axiosImport = importedBinding(manageFile, axiosCall.callee)
      if (!axiosImport?.targetPath) continue
      const configuration = axiosCall.arguments[0]
      if (!plainConfiguration(configuration)) continue
      const url = propertyNamed(configuration, 'url')
      const method = propertyNamed(configuration, 'method')
      const httpMethod = literalString(method?.value)
      if (url?.value?.type !== 'Identifier' || !httpMethod) continue
      const boundUrl = manageFile.references?.get(url.value)?.resolved
      if (boundUrl?.defs.length !== 1 || boundUrl.defs[0].type !== 'Parameter'
          || boundUrl.defs[0].name !== wrapperFunction.params[0] || !stableVariable(boundUrl)) continue
      const requestFile = filesByPath.get(axiosImport.targetPath)
      if (!requestFile || !declaredExport(requestFile, axiosImport.importedName)) continue
      const base = axiosBaseUrl(requestFile, axiosImport.importedName)
      if (!base) continue
      candidates.push({
        mixinFile,
        mixinMethod,
        wrapperCall: call,
        manageFile,
        wrapperFunction,
        wrapperExportName: imported.importedName,
        clientExportName: axiosImport.importedName,
        axiosCall,
        requestFile,
        base,
        httpMethod: httpMethod.toUpperCase(),
        rawUrlExpression: sourceTextAt(mixinFile, call.arguments[0]),
      })
    }
  }
  return candidates.length === 1 ? candidates[0] : null
}

function unitId(file, methodName) {
  return `${file.path}#${methodName}`
}

function segment(file, node, sourceUnit, sourceUnitKind, fromUnit, toUnit) {
  return {
    sourcePath: file.path,
    sourceHash: file.sourceHash,
    sourceRange: sourceRange(node),
    sourceUnitRange: sourceRange(sourceUnit),
    sourceUnitKind,
    fromUnit,
    toUnit,
  }
}

function argumentBindings(call, parameters, sourceFile) {
  return parameters.map((parameter, parameterIndex) => {
    const argument = call.arguments[parameterIndex]
    return argument
      ? {
          parameterIndex,
          parameterName: parameter.name,
          expression: sourceTextAt(sourceFile, argument),
          disposition: 'PASSED',
        }
      : { parameterIndex, parameterName: parameter.name, expression: null, disposition: 'NOT_PASSED' }
  })
}

function requestObservation({ page, instanceKey, pageCall, pageMethodName, pageMethod, urlOwner, loadCall, loadOwner, loadMethodName, loadMethod, pipeline, bindings }) {
  const pageSegment = segment(
    page,
    pageCall,
    pageMethod,
    'FUNCTION',
    unitId(page, pageMethodName),
    unitId(loadOwner, loadMethodName),
  )
  const loadSegment =
    page === loadOwner
      ? []
      : [
          segment(
            loadOwner,
            loadCall,
            loadMethod,
            'FUNCTION',
            unitId(loadOwner, loadMethodName),
            unitId(pipeline.mixinFile, pipeline.mixinMethodName),
          ),
        ]
  return {
    requestId: `${page.path}:${pageCall.range[0]}`,
    pagePath: page.path,
    pageSourceHash: page.sourceHash,
    instanceKey,
    sourceRange: sourceRange(pageCall),
    httpMethod: pipeline.httpMethod,
    rawUrlExpression: pipeline.rawUrlExpression,
    resolvedPath: staticDataListUrl(defaultExportObject(urlOwner)),
    baseUrlExpression: pipeline.base.baseUrlExpression,
    baseUrlStaticFallback: pipeline.base.baseUrlStaticFallback,
    wrapperPath: [
      pageSegment,
      ...loadSegment,
      segment(
        pipeline.mixinFile,
        pipeline.wrapperCall,
        pipeline.mixinMethod,
        'FUNCTION',
        unitId(pipeline.mixinFile, pipeline.mixinMethodName),
        unitId(pipeline.manageFile, pipeline.wrapperExportName),
      ),
      segment(
        pipeline.manageFile,
        pipeline.axiosCall,
        pipeline.wrapperFunction,
        'FUNCTION',
        unitId(pipeline.manageFile, pipeline.wrapperExportName),
        unitId(pipeline.requestFile, pipeline.clientExportName),
      ),
      segment(
        pipeline.requestFile,
        pipeline.base.call,
        pipeline.base.sourceUnit,
        pipeline.base.sourceUnitKind,
        unitId(pipeline.requestFile, pipeline.clientExportName),
        'axios',
      ),
    ],
    argumentBindings: bindings,
  }
}

function childRequestChains(page, children, filesByPath) {
  const pageMethods = methodsOf(defaultExportObject(page))
  const observations = []
  for (const childUse of children) {
    const childOptions = defaultExportObject(childUse.child)
    const childMethods = methodsOf(childOptions)
    for (const [pageMethodName, pageMethod] of pageMethods) {
      for (const pageCall of callsInFunction(pageMethod)) {
        const callPath = memberPath(pageCall.callee)
        const prefix = `this.$refs.${childUse.ref}.`
        if (!callPath?.startsWith(prefix)) continue
        const childMethodName = callPath.slice(prefix.length)
        const childMethod = childMethods.get(childMethodName)
        if (!childMethod) { noteDiscovery(page, 'CHILD_METHOD_UNRESOLVED'); continue }
        for (const loadCall of callsInFunction(childMethod)) {
          const loadPath = memberPath(loadCall.callee)
          if (!loadPath?.startsWith('this.')) continue
          const loadMethodName = loadPath.slice('this.'.length)
          if (loadCall.callee.object?.type !== 'ThisExpression' || childMethods.has(loadMethodName)) continue
          const mixinTarget = mixinMethodTarget(childUse.child, loadMethodName, filesByPath)
          if (!mixinTarget) { noteDiscovery(page, 'COMPONENT_METHOD_BINDING_UNRESOLVED'); continue }
          if (!staticDataListUrl(childOptions)) { noteDiscovery(page, 'STATIC_REQUEST_URL_UNRESOLVED'); continue }
          const pipeline = resolveStaticRequestPipeline(mixinTarget.mixinFile, mixinTarget.method, filesByPath)
          if (!pipeline) { noteDiscovery(page, 'REQUEST_CHAIN_UNCONFIRMED'); continue }
          pipeline.mixinMethodName = mixinTarget.methodName
          observations.push(
            requestObservation({
              page,
              instanceKey: `${page.path}#${childUse.ref}`,
              pageCall,
              pageMethodName,
              pageMethod,
              urlOwner: childUse.child,
              loadCall,
              loadOwner: childUse.child,
              loadMethodName: childMethodName,
              loadMethod: childMethod,
              pipeline,
              bindings: argumentBindings(pageCall, childMethod.params, page),
            }),
          )
        }
      }
    }
  }
  return observations
}

function directPageRequestChains(page, filesByPath) {
  const options = defaultExportObject(page)
  const methods = methodsOf(options)
  const observations = []
  if (!staticDataListUrl(options)) return observations
  for (const [pageMethodName, pageMethod] of methods) {
    for (const pageCall of callsInFunction(pageMethod)) {
      const methodPath = memberPath(pageCall.callee)
      if (!methodPath?.startsWith('this.')) continue
      const mixinMethodName = methodPath.slice('this.'.length)
      if (pageCall.callee.object?.type !== 'ThisExpression' || methods.has(mixinMethodName)) continue
      const mixinTarget = mixinMethodTarget(page, mixinMethodName, filesByPath)
      if (!mixinTarget) { noteDiscovery(page, 'COMPONENT_METHOD_BINDING_UNRESOLVED'); continue }
      const pipeline = resolveStaticRequestPipeline(mixinTarget.mixinFile, mixinTarget.method, filesByPath)
      if (!pipeline) { noteDiscovery(page, 'REQUEST_CHAIN_UNCONFIRMED'); continue }
      pipeline.mixinMethodName = mixinTarget.methodName
      observations.push(
        requestObservation({
          page,
          instanceKey: `${page.path}#default`,
          pageCall,
          pageMethodName,
          pageMethod,
          urlOwner: page,
          loadCall: pageCall,
          loadOwner: page,
          loadMethodName: mixinMethodName,
          loadMethod: pageMethod,
          pipeline,
          bindings: [],
        }),
      )
    }
  }
  return observations
}

function finiteStaticChains(filesByPath) {
  const components = [...filesByPath.values()]
    .filter((file) => file.ast && defaultExportObject(file))
    .sort((left, right) => left.path.localeCompare(right.path))
  const childUses = new Map(components.map((component) => [component.path, componentChildren(component, filesByPath)]))
  const childPaths = new Set([...childUses.values()].flatMap((uses) => uses.map((use) => use.child.path)))
  const observations = []
  for (const component of components) {
    observations.push(...childRequestChains(component, childUses.get(component.path), filesByPath))
    if (!childPaths.has(component.path)) observations.push(...directPageRequestChains(component, filesByPath))
  }
  return observations.sort(
    (left, right) =>
      left.pagePath.localeCompare(right.pagePath) ||
      left.sourceRange.startOffsetUtf16 - right.sourceRange.startOffsetUtf16,
  )
}

function validateRequest(request) {
  if (!request || request.schemaVersion !== REQUEST_SCHEMA || !Array.isArray(request.files)) {
    throw new Error('frontend syntax request is invalid')
  }
  for (const file of request.files) {
    if (
      !file ||
      typeof file.path !== 'string' ||
      typeof file.sourceHash !== 'string' ||
      typeof file.sourceText !== 'string' ||
      sourceHash(file.sourceText) !== file.sourceHash
    ) {
      throw new Error('SOURCE_HASH_MISMATCH')
    }
  }
}

function noteDiscovery(file, code) {
  file.discoveryNotices ??= new Set()
  file.discoveryNotices.add(code)
}

function scan(request) {
  validateRequest(request)
  const selectedRoots = Array.isArray(request.selectedRoots) ? request.selectedRoots : []
  const aliases = request.aliases && typeof request.aliases === 'object' ? request.aliases : {}
  const files = request.files.map((file) => ({ ...file }))
  const filesByPath = new Map()
  for (const file of files) {
    if (filesByPath.has(file.path)) throw new Error('frontend syntax input has duplicate paths')
    filesByPath.set(file.path, file)
  }
  const records = []
  const diagnostics = []
  for (const file of files) {
    let status = selected(file.path, selectedRoots) && supported(file.path) ? 'PARSED' : 'NOT_INSPECTED'
    if (status === 'PARSED') {
      try {
        file.ast = parseFile(file)
      } catch {
        status = 'FAILED'
        diagnostics.push({
          code: 'SYNTAX_PARSE_FAILED',
          sourcePath: file.path,
          sourceHash: file.sourceHash,
          requestId: null,
          path: file.path,
        })
      }
    }
    records.push({
      schemaVersion: RESPONSE_SCHEMA,
      recordType: 'FILE',
      key: file.path,
      payload: { path: file.path, sourceHash: file.sourceHash, status },
    })
  }
  for (const file of files) {
    if (file.ast) {
      file.imports = importsFor(file, aliases, filesByPath)
      for (const imported of file.imports.values()) {
        const local = imported.sourceSpecifier.startsWith('.') || Object.keys(aliases)
          .some((alias) => imported.sourceSpecifier.startsWith(alias.replace(/\/$/, '') + '/'))
        if (local && !imported.targetPath) noteDiscovery(file, 'LOCAL_IMPORT_UNRESOLVED')
      }
    }
  }
  const observations = finiteStaticChains(filesByPath)
  const coveredFiles = new Set(observations.flatMap((observation) => [observation.pagePath,
    ...observation.wrapperPath.map((wrapper) => wrapper.sourcePath)]))
  for (const observation of observations) {
    records.push({ schemaVersion: RESPONSE_SCHEMA, recordType: 'HTTP_REQUEST', key: observation.requestId, payload: observation })
  }
  for (const file of files) {
    if (!file.ast) continue
    if (file.scopeUnavailable) noteDiscovery(file, 'SCOPE_BINDING_UNAVAILABLE')
    if (file.path.endsWith('.vue') && !coveredFiles.has(file.path)) noteDiscovery(file, 'NO_SUPPORTED_HTTP_CHAIN_FOUND')
    const coveredCalls = new Set(observations.flatMap((observation) => observation.wrapperPath
      .filter((wrapper) => wrapper.sourcePath === file.path).map((wrapper) => wrapper.sourceRange.startOffsetUtf16)))
    for (const call of walkAll(file.ast, (node) => node.type === 'CallExpression')) {
      const callee = call.callee
      const globalFetch = callee.type === 'Identifier' && callee.name === 'fetch'
        && !file.references?.get(callee)?.resolved
      const factory = callee.type === 'MemberExpression' && !callee.computed ? importedBinding(file, callee.object) : null
      if ((globalFetch || (factory?.sourceSpecifier === 'axios' && !factory.targetPath))
          && !coveredCalls.has(call.range[0])) noteDiscovery(file, 'UNSUPPORTED_NETWORK_CALL')
    }
    if (walkAll(file.ast, (node) => node.type === 'ImportExpression').length)
      noteDiscovery(file, 'DYNAMIC_IMPORT_UNSUPPORTED')
    for (const code of [...(file.discoveryNotices ?? [])].sort()) {
      diagnostics.push({ code, sourcePath: file.path, sourceHash: file.sourceHash, requestId: null })
    }
  }
  for (const diagnostic of diagnostics) {
    records.push({
      schemaVersion: RESPONSE_SCHEMA,
      recordType: 'DIAGNOSTIC',
      key: `${diagnostic.sourcePath}:${diagnostic.code}`,
      payload: diagnostic,
    })
  }
  return records
}

function projectionParserOptions(filePath) {
  return {
    sourceType: 'module',
    ecmaVersion: 'latest',
    filePath,
    ecmaFeatures: {
      jsx: true,
    },
    vueFeatures: {
      filter: true,
      interpolationAsNonHTML: false,
    },
  }
}

function parseProjectionSource(sourceText, filePath) {
  return parser.parseForESLint(sourceText, projectionParserOptions(filePath))
}

function jsonObjectWithExactKeys(value, keys, label) {
  if (!value || Array.isArray(value) || typeof value !== 'object') {
    throw new Error(`${label} must be an object`)
  }
  const actual = Object.keys(value)
  if (actual.length !== keys.length || !keys.every((key) => Object.hasOwn(value, key))) {
    throw new Error(`${label} has an invalid shape`)
  }
}

function assertProjectionJsonObjectShape(rawRequest) {
  const parsed = parser.parseForESLint(
    `const projectionWire = (${rawRequest})`,
    projectionParserOptions('projection-wire.js'),
  ).ast
  const expression = parsed.body[0]?.declarations?.[0]?.init
  if (!expression || expression.type !== 'ObjectExpression') {
    throw new Error('projection request must be a JSON object')
  }
  assertNoDuplicateJsonObjectKeys(expression)
}

function assertNoDuplicateJsonObjectKeys(node) {
  if (!node || typeof node !== 'object') return
  if (node.type === 'ObjectExpression') {
    const names = new Set()
    for (const property of node.properties) {
      if (
        !property ||
        property.type !== 'Property' ||
        property.computed ||
        property.kind !== 'init' ||
        property.key?.type !== 'Literal' ||
        typeof property.key.value !== 'string'
      ) {
        throw new Error('projection request must keep JSON object syntax')
      }
      if (names.has(property.key.value)) {
        throw new Error('projection request contains duplicate JSON object keys')
      }
      names.add(property.key.value)
      assertNoDuplicateJsonObjectKeys(property.value)
    }
    return
  }
  if (node.type === 'ArrayExpression') {
    for (const entry of node.elements) assertNoDuplicateJsonObjectKeys(entry)
    return
  }
  if (node.type !== 'Literal') {
    throw new Error('projection request must keep JSON value syntax')
  }
}

function validateProjectionRequest(rawRequest, request) {
  assertProjectionJsonObjectShape(rawRequest)
  jsonObjectWithExactKeys(request, ['schemaVersion', 'operation', 'bodies'], 'projection request')
  if (request.schemaVersion !== PROJECTION_REQUEST_SCHEMA || request.operation !== PROJECTION_OPERATION) {
    throw new Error('projection request operation or schema is invalid')
  }
  if (!Array.isArray(request.bodies)) {
    throw new Error('projection request bodies must be an array')
  }
  const bodyRefs = new Set()
  for (const body of request.bodies) {
    jsonObjectWithExactKeys(
      body,
      ['bodyRef', 'language', 'exactText', 'bodyDigest'],
      'projection request body',
    )
    if (
      typeof body.bodyRef !== 'string' ||
      body.bodyRef.trim().length === 0 ||
      typeof body.language !== 'string' ||
      body.language.trim().length === 0 ||
      typeof body.exactText !== 'string' ||
      typeof body.bodyDigest !== 'string' ||
      !/^[0-9a-f]{64}$/.test(body.bodyDigest) ||
      sourceHash(body.exactText) !== body.bodyDigest ||
      bodyRefs.has(body.bodyRef)
    ) {
      throw new Error('projection request body is invalid')
    }
    bodyRefs.add(body.bodyRef)
  }
}

function projectionSpan(sourceText, start, end, kind) {
  if (
    !Number.isInteger(start) ||
    !Number.isInteger(end) ||
    start < 0 ||
    end <= start ||
    end > sourceText.length ||
    splitsSurrogatePair(sourceText, start) ||
    splitsSurrogatePair(sourceText, end)
  ) {
    throw new Error('projection parser produced an invalid UTF-16 source span')
  }
  return { startOffsetUtf16: start, lengthUtf16: end - start, kind }
}

function nodeProjectionSpan(sourceText, node, offset, kind) {
  if (!node || !Array.isArray(node.range) || node.range.length !== 2) {
    throw new Error('projection parser omitted a source range')
  }
  return projectionSpan(sourceText, node.range[0] - offset, node.range[1] - offset, kind)
}

function splitsSurrogatePair(sourceText, offset) {
  if (offset <= 0 || offset >= sourceText.length) return false
  const previous = sourceText.charCodeAt(offset - 1)
  const next = sourceText.charCodeAt(offset)
  return previous >= 0xd800 && previous <= 0xdbff && next >= 0xdc00 && next <= 0xdfff
}

function projectionOwnerKey(node, offset, prefix) {
  if (!node || !Array.isArray(node.range) || node.range.length !== 2) {
    throw new Error('projection parser omitted a lexical owner range')
  }
  const start = node.range[0] - offset
  if (!Number.isInteger(start) || start < 0) throw new Error('projection lexical owner is out of range')
  return `${prefix}:${start}`
}

function newProjectionScope(parent, ownerKey) {
  return { parent, ownerKey, bindings: new Map() }
}

function declareProjectionBinding(scope, name, init) {
  if (!name) return
  const previous = scope.bindings.get(name)
  scope.bindings.set(name, { init, ambiguous: previous !== undefined })
}

function projectionBinding(scope, name) {
  let current = scope
  while (current) {
    if (current.bindings.has(name)) return { scope: current, binding: current.bindings.get(name) }
    current = current.parent
  }
  return null
}

function hasOuterProjectionBinding(scope, name) {
  let current = scope.parent
  while (current) {
    if (current.bindings.has(name)) return true
    current = current.parent
  }
  return false
}

function directProjectionMemberTarget(node) {
  if (
    !node ||
    node.type !== 'MemberExpression' ||
    node.computed ||
    node.object?.type !== 'Identifier' ||
    node.property?.type !== 'Identifier'
  ) {
    return null
  }
  return { root: node.object.name, target: `${node.object.name}.${node.property.name}` }
}

function projectionPropertyName(property) {
  if (!property || property.type !== 'Property' || property.computed) return null
  if (property.key?.type === 'Identifier') return property.key.name
  if (property.key?.type === 'Literal' && typeof property.key.value === 'string') return property.key.value
  return null
}

function projectionScalarLiteral(node) {
  if (node?.type === 'Literal') {
    if (typeof node.value === 'string' || typeof node.value === 'boolean' || node.value === null) {
      return { supported: true, value: node.value }
    }
    if (
      typeof node.value === 'number' &&
      Number.isSafeInteger(node.value) &&
      !Object.is(node.value, -0)
    ) {
      return { supported: true, value: node.value }
    }
    return { supported: false }
  }
  if (
    node?.type === 'UnaryExpression' &&
    (node.operator === '+' || node.operator === '-') &&
    node.argument?.type === 'Literal' &&
    typeof node.argument.value === 'number'
  ) {
    const value = node.operator === '-' ? -node.argument.value : node.argument.value
    if (Number.isSafeInteger(value) && !Object.is(value, -0)) return { supported: true, value }
  }
  return { supported: false }
}

function addProjectionUnsupported(result, sourceText, node, offset, code, detail) {
  result.unsupported.push({
    code,
    span: nodeProjectionSpan(sourceText, node, offset, 'UNSUPPORTED'),
    detail,
  })
}

function isProjectionObjectAssignInitializer(init, scope) {
  return (
    init?.type === 'CallExpression' &&
    init.callee?.type === 'MemberExpression' &&
    init.callee.computed === false &&
    init.callee.object?.type === 'Identifier' &&
    init.callee.object.name === 'Object' &&
    init.callee.property?.type === 'Identifier' &&
    init.callee.property.name === 'assign' &&
    init.arguments.length > 0 &&
    projectionBinding(scope, 'Object') === null
  )
}

function isProjectionObjectInitializer(init, scope) {
  return init?.type === 'ObjectExpression' || isProjectionObjectAssignInitializer(init, scope)
}

function inspectProjectionObjectInitializer(node, scope, conditional, context) {
  if (node.id?.type !== 'Identifier' || !isProjectionObjectInitializer(node.init, scope)) return
  if (node.init.type !== 'ObjectExpression') return
  for (const property of node.init.properties) {
    const name = projectionPropertyName(property)
    const scalar = name && property.value ? projectionScalarLiteral(property.value) : { supported: false }
    if (name && scalar.supported) {
      context.assignments.push({
        ownerKey: scope.ownerKey,
        target: `${node.id.name}.${name}`,
        value: scalar.value,
        sourceSpan: nodeProjectionSpan(context.sourceText, property, context.offset, 'LITERAL_ASSIGNMENT'),
        conditional,
      })
    } else if (property) {
      addProjectionUnsupported(
        context,
        context.sourceText,
        property,
        context.offset,
        'NON_LITERAL_ASSIGNMENT',
        'Object initializer property is not a definite scalar literal.',
      )
    }
  }
}

function inspectProjectionAssignment(node, scope, conditional, context) {
  const target = directProjectionMemberTarget(node.left)
  if (!target) {
    if (node.left?.type === 'MemberExpression') {
      addProjectionUnsupported(
        context,
        context.sourceText,
        node,
        context.offset,
        'NON_LITERAL_ASSIGNMENT',
        'Computed or indirect member assignment is not a finite literal candidate.',
      )
    }
    return
  }
  if (node.operator !== '=') {
    addProjectionUnsupported(
      context,
      context.sourceText,
      node,
      context.offset,
      'NON_LITERAL_ASSIGNMENT',
      'Only direct member assignments using = can be literal candidates.',
    )
    return
  }
  const resolved = projectionBinding(scope, target.root)
  if (
    !resolved ||
    resolved.binding.ambiguous ||
    !isProjectionObjectInitializer(resolved.binding.init, resolved.scope)
  ) {
    addProjectionUnsupported(
      context,
      context.sourceText,
      node,
      context.offset,
      resolved && hasOuterProjectionBinding(resolved.scope, target.root)
        ? 'AMBIGUOUS_LEXICAL_OWNER'
        : 'NON_LITERAL_ASSIGNMENT',
      'The member owner is not one definite same-owner object initializer.',
    )
    return
  }
  const scalar = projectionScalarLiteral(node.right)
  if (!scalar.supported) {
    addProjectionUnsupported(
      context,
      context.sourceText,
      node,
      context.offset,
      'NON_LITERAL_ASSIGNMENT',
      'The assignment right-hand side is not a supported scalar literal.',
    )
    return
  }
  context.assignments.push({
    ownerKey: resolved.scope.ownerKey,
    target: target.target,
    value: scalar.value,
    sourceSpan: nodeProjectionSpan(context.sourceText, node, context.offset, 'LITERAL_ASSIGNMENT'),
    conditional,
  })
}

function projectionChildNodes(node) {
  const children = []
  for (const [key, value] of Object.entries(node)) {
    if (['parent', 'tokens', 'comments', 'loc', 'range', 'start', 'end', 'templateBody'].includes(key)) continue
    if (Array.isArray(value)) {
      for (const child of value) if (child && typeof child === 'object' && child.type) children.push(child)
    } else if (value && typeof value === 'object' && value.type) {
      children.push(value)
    }
  }
  return children
}

function collectProjectionSyntax(root, sourceText, offset) {
  const context = { sourceText, offset, assignments: [], unsupported: [], visited: new WeakSet() }
  const programScope = newProjectionScope(null, 'program:0')

  function visitFunction(node, parentScope, conditional) {
    if (node.type === 'FunctionDeclaration' && node.id?.type === 'Identifier') {
      declareProjectionBinding(parentScope, node.id.name, null)
    }
    const scope = newProjectionScope(parentScope, projectionOwnerKey(node, offset, 'function'))
    for (const parameter of node.params ?? []) {
      if (parameter?.type === 'Identifier') declareProjectionBinding(scope, parameter.name, null)
    }
    if (node.body?.type === 'BlockStatement') {
      for (const statement of node.body.body) visit(statement, scope, conditional)
    } else if (node.body) {
      visit(node.body, scope, conditional)
    }
  }

  function visit(node, scope, conditional) {
    if (!node || typeof node !== 'object' || context.visited.has(node)) return
    context.visited.add(node)
    if (
      node.type === 'FunctionDeclaration' ||
      node.type === 'FunctionExpression' ||
      node.type === 'ArrowFunctionExpression'
    ) {
      visitFunction(node, scope, conditional)
      return
    }
    if (node.type === 'Program') {
      for (const statement of node.body) visit(statement, scope, conditional)
      return
    }
    if (node.type === 'BlockStatement') {
      const block = newProjectionScope(scope, projectionOwnerKey(node, offset, 'block'))
      for (const statement of node.body) visit(statement, block, conditional)
      return
    }
    if (node.type === 'VariableDeclarator') {
      if (node.id?.type === 'Identifier') declareProjectionBinding(scope, node.id.name, node.init ?? null)
      inspectProjectionObjectInitializer(node, scope, conditional, context)
      if (node.init) visit(node.init, scope, conditional)
      return
    }
    if (node.type === 'AssignmentExpression') {
      inspectProjectionAssignment(node, scope, conditional, context)
      visit(node.left, scope, conditional)
      visit(node.right, scope, conditional)
      return
    }
    if (node.type === 'IfStatement') {
      visit(node.test, scope, conditional)
      visit(node.consequent, scope, true)
      visit(node.alternate, scope, true)
      return
    }
    if (node.type === 'ConditionalExpression') {
      visit(node.test, scope, conditional)
      visit(node.consequent, scope, true)
      visit(node.alternate, scope, true)
      return
    }
    if (node.type === 'LogicalExpression') {
      visit(node.left, scope, conditional)
      visit(node.right, scope, true)
      return
    }
    if (node.type === 'ForStatement') {
      visit(node.init, scope, conditional)
      visit(node.test, scope, true)
      visit(node.update, scope, true)
      visit(node.body, scope, true)
      return
    }
    if (node.type === 'ForInStatement' || node.type === 'ForOfStatement' || node.type === 'WhileStatement') {
      for (const child of projectionChildNodes(node)) visit(child, scope, true)
      return
    }
    if (node.type === 'DoWhileStatement') {
      visit(node.body, scope, true)
      visit(node.test, scope, true)
      return
    }
    if (node.type === 'SwitchStatement') {
      visit(node.discriminant, scope, conditional)
      for (const switchCase of node.cases) visit(switchCase, scope, true)
      return
    }
    if (node.type === 'CatchClause') {
      visit(node.param, scope, true)
      visit(node.body, scope, true)
      return
    }
    for (const child of projectionChildNodes(node)) visit(child, scope, conditional)
  }

  visit(root, programScope, false)
  return { assignments: context.assignments, unsupported: context.unsupported }
}

function completeVueDocument(document) {
  return (
    document &&
    document.type === 'VDocumentFragment' &&
    Array.isArray(document.children) &&
    document.children.some((child) => child?.type === 'VElement')
  )
}

function projectionLayoutMoves(document, sourceText) {
  if (!completeVueDocument(document)) return []
  const ranges = []
  for (const element of walkAll(document, (node) => node.type === 'VElement')) {
    if (element.name === 'style' && element.parent?.type === 'VDocumentFragment') {
      ranges.push({ ...nodeProjectionSpan(sourceText, element, 0, 'STYLE_BLOCK') })
      continue
    }
    for (const attribute of element.startTag?.attributes ?? []) {
      const name = attribute?.key?.name
      if (
        attribute?.type === 'VAttribute' &&
        attribute.directive === false &&
        (name === 'class' || name === 'style')
      ) {
        ranges.push({ ...nodeProjectionSpan(sourceText, attribute, 0, 'STATIC_DECORATION') })
      }
    }
  }
  ranges.sort(
    (left, right) =>
      left.startOffsetUtf16 - right.startOffsetUtf16 || right.lengthUtf16 - left.lengthUtf16,
  )
  const normalized = []
  for (const range of ranges) {
    const previous = normalized[normalized.length - 1]
    if (!previous) {
      normalized.push(range)
      continue
    }
    const previousEnd = previous.startOffsetUtf16 + previous.lengthUtf16
    const rangeEnd = range.startOffsetUtf16 + range.lengthUtf16
    if (range.startOffsetUtf16 < previousEnd) {
      if (rangeEnd <= previousEnd) continue
      throw new Error('projection layout ranges overlap')
    }
    normalized.push(range)
  }
  return normalized
}

function projectionPartition(sourceText, movedSpans) {
  const retainedSpans = []
  let cursor = 0
  for (const moved of movedSpans) {
    if (cursor < moved.startOffsetUtf16) {
      retainedSpans.push(projectionSpan(sourceText, cursor, moved.startOffsetUtf16, 'SOURCE'))
    }
    cursor = moved.startOffsetUtf16 + moved.lengthUtf16
  }
  if (cursor < sourceText.length) retainedSpans.push(projectionSpan(sourceText, cursor, sourceText.length, 'SOURCE'))
  return { retainedSpans, movedSpans }
}

function parseProjectionBody(sourceText) {
  try {
    const vue = parseProjectionSource(sourceText, 'projection.vue')
    const document = vue.services?.getDocumentFragment?.()
    if (completeVueDocument(document)) return { root: vue.ast, document, offset: 0 }
  } catch {
    // The JavaScript parse attempt below, then the two bounded wrappers, decide whether fallback is needed.
  }
  try {
    const javascript = parseProjectionSource(sourceText, 'projection.js')
    return { root: javascript.ast, document: null, offset: 0 }
  } catch {
    // Method bodies require one of the fixed syntactic wrappers below; no source is executed.
  }
  try {
    const prefix = '({'
    const wrapped = parseProjectionSource(`${prefix}${sourceText}\n})`, 'projection.js').ast
    const expression = wrapped.body[0]?.expression
    const object = expression?.type === 'ObjectExpression' ? expression : expression?.expression
    const root = object?.type === 'ObjectExpression' ? object.properties?.[0]?.value : null
    if (root) return { root, document: null, offset: prefix.length }
  } catch {
    // An anonymous function fragment uses a different fixed wrapper.
  }
  const prefix = '({projectionBody'
  const wrapped = parseProjectionSource(`${prefix}${sourceText}\n})`, 'projection.js').ast
  const expression = wrapped.body[0]?.expression
  const object = expression?.type === 'ObjectExpression' ? expression : expression?.expression
  const root = object?.type === 'ObjectExpression' ? object.properties?.[0]?.value?.body : null
  if (!root) throw new Error('projection wrapper did not produce an anonymous method body')
  return { root, document: null, offset: prefix.length }
}

function wholeProjection(body, code, detail) {
  const span =
    body.exactText.length === 0
      ? null
      : projectionSpan(body.exactText, 0, body.exactText.length, 'SOURCE')
  return {
    bodyRef: body.bodyRef,
    bodyDigest: body.bodyDigest,
    retainedSpans: span ? [span] : [],
    movedSpans: [],
    assignments: [],
    unsupported: span ? [{ code, span: { ...span, kind: 'UNSUPPORTED' }, detail }] : [],
  }
}

function projectBody(body) {
  if (body.exactText.length === 0) return wholeProjection(body, 'EMPTY_BODY', 'Selected body is empty.')
  try {
    const parsed = parseProjectionBody(body.exactText)
    const syntax = collectProjectionSyntax(parsed.root, body.exactText, parsed.offset)
    const movedSpans = projectionLayoutMoves(parsed.document, body.exactText)
    const partition = projectionPartition(body.exactText, movedSpans)
    return {
      bodyRef: body.bodyRef,
      bodyDigest: body.bodyDigest,
      retainedSpans: partition.retainedSpans,
      movedSpans: partition.movedSpans,
      assignments: syntax.assignments,
      unsupported: syntax.unsupported,
    }
  } catch {
    return wholeProjection(
      body,
      'UNSUPPORTED_SOURCE_SYNTAX',
      'Selected source could not be safely projected with the finite AST adapter.',
    )
  }
}

function projectSource(rawRequest, request) {
  validateProjectionRequest(rawRequest, request)
  return {
    schemaVersion: PROJECTION_RESPONSE_SCHEMA,
    bodies: request.bodies.map(projectBody),
  }
}

function projectionAttempt(request) {
  return (
    request &&
    typeof request === 'object' &&
    !Array.isArray(request) &&
    (Object.hasOwn(request, 'operation') || request.schemaVersion === PROJECTION_REQUEST_SCHEMA)
  )
}

function main() {
  const input = fs.readFileSync(0, 'utf8')
  const requests = input.split(/\r?\n/).filter((line) => line.length > 0)
  for (const line of requests) {
    const request = JSON.parse(line)
    if (projectionAttempt(request)) {
      process.stdout.write(`${JSON.stringify(projectSource(line, request))}\n`)
      continue
    }
    const records = scan(request)
    for (const record of records) process.stdout.write(`${JSON.stringify(record)}\n`)
  }
}

try {
  main()
} catch (failure) {
  process.stderr.write(`${failure instanceof Error ? failure.message : String(failure)}\n`)
  process.exitCode = 1
}
