# Vault economy

Requires Vault and a registered Economy provider. Set `price: 500` under an existing cosmetic in config.yml to enable purchases. No price means admin grant only. Player must have the cosmetic permission. Click twice within ten seconds to confirm the price. Purchases grant ownership without equipping. No automatic purchase through equip commands.

If storage fails after withdrawal, a compensating refund is attempted. Unknown withdrawal/refund outcomes block further purchases for that player until restart and are logged for manual reconciliation. No durable transaction journal or cross-provider atomicity yet; do not enable production sales until runtime and crash-recovery QA. No demo prices enabled by default.
