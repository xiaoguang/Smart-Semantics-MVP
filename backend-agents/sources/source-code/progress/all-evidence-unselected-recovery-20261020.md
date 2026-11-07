# Unselected recovery origin verification

Status: COMPLETE

Root cause: unselectedGenerationBudget counted dispatches but did not check recovery receipts or first-answer lineage. Missing selected could bypass the exact recovery source gate.

Scope: FullRunVerification + directly related fixtures/docs/classes only. Reproduce supplied isolated fixture RED; add no-selected lineage that distinguishes initial ordinary failure (no receipt needed), unanswered format recovery (exact helper/FAILED receipt required), and true-answer local correction (exact prior raw required). Preserve initial+3 budget. No Runner/helper/Provider/live data changes.

Delivered/installed NEW/classes: FullRunVerification.unselectedGenerationOrigins + FullUnselectedRecoveryTest. Supplied isolated fixture reproduced RED whole=true/errors0, then missing/tampered receipt, changed original FAILED pattern and wrong previous raw rejected. Ordinary no-selected initial failure without extras and legal initial+3 all-unanswered recovery chain pass; real-answer correction without recovery receipt passes. Existing selected recovery lineage and old verifier fixture suites remain GREEN. Exact origin classification retained per unselected row; shared dispatch cap unchanged. Logs NEW/unselected-recovery-verification. No Runner/helper/Provider/live data changes.
