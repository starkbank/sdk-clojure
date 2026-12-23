# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/)
and this project adheres to the following versioning pattern:

Given a version number MAJOR.MINOR.PATCH, increment:

- MAJOR version when the **API** version is incremented. This may include backwards incompatible changes;
- MINOR version when **breaking changes** are introduced OR **new functionalities** are added in a backwards compatible manner;
- PATCH version when backwards compatible bug **fixes** are implemented.


## [Unreleased]
### Added
- PublicKey resource with query and page methods
- Transfer.Rule, Invoice.Rule, BrcodePayment.Rule, DynamicBrcode.Rule and MerchantSession.AllowedInstallment sub-resources
- CardMethod, DynamicBrcode and CorporateRule resources
- CorporateBalance, CorporateCard, CorporateHolder, CorporateInvoice, CorporatePurchase, CorporateTransaction and CorporateWithdrawal resources, with their Log sub-resources
- MerchantCard, MerchantCategory, MerchantCountry, MerchantInstallment, MerchantPurchase and MerchantSession resources, with their Log sub-resources
- Split, SplitReceiver and SplitProfile resources, with their Log sub-resources
- InvoicePullRequest and InvoicePullSubscription resources, with their Log sub-resources
- VerifiedAccount and VerifiedTransfer resources, with VerifiedAccount.Log
- Clojure core dependencies
- Request resource
- BoletoCustomer resource
- BoletoLink resource
- CorporatePurchase.parse fetches up to 10 Stark public keys on every call and accepts a signature made by any of them; it skips a key the library cannot read, treats a malformed signature as invalid without requesting the keys, and raises an ex-info with the unknownError code when the key request fails or its response is unusable (except a 400 or 500 with a JSON object body, which raises the core's ex-info)
- CostCenter resource with create, get, query, page, update and delete functions
- FixedInvestment resource with create, get, query, page, patch and position functions, and FixedInvestment log sub-resource
### Changed
- Event.parse fetches up to 10 public keys instead of only the newest one
- Event.parse skips a listed public key the library cannot read (invalid PEM, RSA, Ed25519, P-256, a DER of the wrong structure or an entry without content) instead of failing
- Event.parse raises the invalid-signature error for a malformed signature without requesting the keys, instead of a raw exception
- Event.parse raises an ex-info with the unknownError code when the public key response has no publicKeys list or is not JSON, when the request fails, or when a failed request has a body that is not a JSON object (except a 400 or 500 with a JSON object body, which raises the core's ex-info), so a failed fetch is never reported as an invalid signature
- Event.parse raises an ex-info with the unknownError code, keeping the core's message, when the user, the environment or the private key is missing or invalid (for example "please set an environment"), where it raised the core's IllegalArgumentException; the core validates them inside the same call that requests the keys, so CorporatePurchase.parse behaves the same
- starkcore to v0.3.0
### Deprecated
- MerchantSession.purchase function, since card data must be sent directly from the front-end to the Stark Bank API
### Fixed
- put-raw was calling the core's patch-raw, so every PUT issued by the SDK was sent as a PATCH
- core dependency now points at com.starkinfra/starkcore, since org.clojars.stark-mtkgs/core-clojure 0.1.0 is not published anywhere and left the project unbuildable
- Event and CorporatePurchase required starkbank.utils.parse, which lived under test/, so a jar built from src could not load them; they now use the same functions from core-clojure.utils.case

## [2.5.2] - 2021-11-10
### Changed
- java sdk version to 2.8.2

## [2.5.1] - 2021-11-04
### Changed
- java sdk version to 2.8.1

## [2.5.0] - 2021-08-20
### Added
- "payment" account type for Pix related resources
- missing parameters to boleto, brcode-payment, dict-key, event, transfer and workspace resources
- workspace/update to allow parameter updates
- event.attempt sub-resource to allow retrieval of information on failed webhook event delivery attempts
- pdf method for retrieving PDF receipts from reversed invoice logs
- page functions as a manual-pagination alternative to queries
- institution resource to allow query of institutions recognized by the Brazilian Central Bank for Pix and TED transactions
- tax-payment resource
- darf-payment resource
- support for scheduled invoices, which will display discounts, fine, interest, etc. on the users banking interface when dates are used instead of datetimes
- payment-preview resource to preview multiple types of payments before confirmation: brcode-preview, boleto-preview, utility-preview and tax-preview

## [2.4.0] - 2021-03-04
### Added
- invoice.transaction-ids property to allow invoice ledger transaction look-up
- invoice.link property to allow easy access to invoice webpage

## [2.3.1] - 2021-03-04
### Fixed
- bug when no expiration is passed to invoice resource

## [2.3.0] - 2021-02-08
### Added
- invoice.payment sub-resource to allow retrieval of invoice payment information

## [2.2.0] - 2021-01-25
### Added
- organization user
- workspace resource
- transfer.account-type property to allow "checking", "salary" or "savings" account specification
- transfer.external-id property to allow users to take control over duplication filters
### Fixed
- missing brcode-payment in payment-request

## [2.1.0] - 2020-12-14
### Change
- starkbank.user/set-default-user to starkbank.settings/user

## [2.0.0] - 2020-12-01
### Added
- invoice resource to load your account with dynamic QR Codes
- dict-key resource to get DICT (PIX) key parameters
- deposit resource to receive transfers passively
- brcode-payment and BrcodePreview resources to pay static and dynamic PIX QR Codes
- PIX support in transfer resource
- boleto-holmes to investigate boleto status according to CIP
- our-number attribute to Boleto
- payment-request resource to pass payments through manual approval flow
- transfer.scheduled parameter to allow transfer scheduling
- transfer/delete to cancel scheduled transfers
- transaction query by ids
- transaction query by tags
- transfer query by ids
- transfer query by tax-id
- boleto/pdf layout and hidden-fields options
- Global error language setting
- Travis CI configuration
### Change
- starkbank.user/set to starkbank.settings/set-default-user

## [0.2.0] - 2020-05-12
### Added
- "receiver-name" & "receiver-tax-id" properties to Boleto entities

## [0.1.4] - 2020-05-09
### Changed
- SDK Java repo to com.starkbank/sdk

## [0.1.3] - 2020-05-07
### Fixed
- boleto amount type

## [0.1.2] - 2020-05-07
### Changed
- Local Java SDK JAR to remote (Maven Central)

## [0.1.1] - 2020-05-07
### Fixed
- Warnings

## [0.1.0] - 2020-05-07
### Added
- Full Stark Bank API v2 compatibility
