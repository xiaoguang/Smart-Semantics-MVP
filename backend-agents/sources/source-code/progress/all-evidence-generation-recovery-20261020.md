# Ended whitespace/max-output initial generation recovery

Status: COMPLETE

Scope: private FullGenerationRecovery request preparation and exact FullRunVerification lineage only. Preserve real FAILED call, diagnostic bytes, source, answers, selected and Runner. Zero Provider. Narrow gate requires ended FAILED, exact actual-request/prompt/schema receipts, no answer/raw capture, actual long whitespace immediately preceding max_output_tokens diagnostics, and input within existing limits. Root cause remains unknown; original JSON instructions/output-schema already present.

Budget: recovery takes localCorrectionRound 1..3 in corrections/task/round-N; no actualPriorAnswer without a real answer. V2.correct reads the used round and will only use remaining rounds. Total generation dispatches per task <= initial+3; uncertain STARTED, success, general failures, request drift, round4 rejected. Direct real failure RED->GREEN and synthetic negative/lineage fixtures only; no heavy suite.

Delivered/installed NEW/classes: FullGenerationRecovery + real direct gate test + two synthetic lineage cases; FullRunVerification explicit recovery branch and actual dispatch budget for selected/missing candidates. Real failure RED -> GREEN; negative uncertain/general/success/answer/round4/digest/input limit/semantic failure rejected. Failure->recovery1->correction2 and failure->failedRecovery1->recovery2->correction3 both GREEN; missing receipt/extra round4 rejected; prior verifier fixtures GREEN. No RootRunner/Provider/actual task/correction/selected/progress/source/old failure writes. Private mechanism and verifier docs updated. Root owns eventual six-worker integration.
