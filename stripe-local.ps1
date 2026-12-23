# Reenvío exclusivo para el sandbox de desarrollo. Ejecutar junto al backend local.
$ErrorActionPreference = 'Stop'
$cli = Join-Path $PSScriptRoot '../../work/petshop-runtime/stripe-cli/stripe.exe'
if (!(Test-Path -LiteralPath $cli)) { $cli = (Get-Command stripe.exe).Source }
$config = Get-Content -LiteralPath (Join-Path $PSScriptRoot '.env') -Raw | ConvertFrom-StringData
if ($config.STRIPE_SECRET_KEY -notmatch '^(sk|rk)_test_' -or $config.STRIPE_WEBHOOK_SECRET -notmatch '^whsec_') {
    throw 'Revisa las credenciales de prueba del backend.'
}
$anterior = $env:STRIPE_API_KEY
try {
    $env:STRIPE_API_KEY = $config.STRIPE_SECRET_KEY
    $firma = & $cli listen --print-secret
    if ($LASTEXITCODE -ne 0 -or $firma -cne $config.STRIPE_WEBHOOK_SECRET) {
        throw 'La firma local no coincide. Revisa STRIPE_WEBHOOK_SECRET antes de aceptar pagos.'
    }
    $eventos = 'checkout.session.completed,checkout.session.async_payment_succeeded,checkout.session.expired,checkout.session.async_payment_failed'
    & $cli listen --events $eventos --forward-to http://127.0.0.1:8080/api/payments/webhook 2>&1 |
        ForEach-Object { "$_" -replace 'whsec_\S+', '[firma]' }
} finally {
    $env:STRIPE_API_KEY = $anterior
}
