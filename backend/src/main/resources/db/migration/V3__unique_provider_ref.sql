-- V3: webhooks find their payment by the provider's reference, so it must be
-- unique per provider. The index behind this constraint also makes the lookup fast.
ALTER TABLE payments
    ADD CONSTRAINT ux_payments_provider_ref UNIQUE (provider, provider_ref);
