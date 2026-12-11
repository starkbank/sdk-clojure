(ns starkbank.fixed-investment.position
  "The FixedInvestment.Position map displays the consolidated position of your
  FixedInvestments between two dates. It has no endpoints of its own: it is the map
  returned by starkbank.fixed-investment/position.

  ## Attributes (return-only):
    - `:initial-nominal-amount` [integer]: nominal amount invested at the start date, in cents. ex: 161265163 (= R$ 1,612,651.63)
    - `:deposited-amount` [integer]: amount deposited into investments in the period, in cents. ex: 1900000 (= R$ 19,000.00)
    - `:withdrawn-amount` [integer]: amount withdrawn from investments in the period, in cents. ex: 417054 (= R$ 4,170.54)
    - `:yield-amount` [integer]: gross yield in the period, in cents. ex: 81894 (= R$ 818.94)
    - `:final-nominal-amount` [integer]: nominal amount invested at the end date, in cents. ex: 162829295 (= R$ 1,628,292.95)
    - `:ir-preview` [integer]: preview of the income tax (IR) due, in cents. ex: 1256365 (= R$ 12,563.65)
    - `:regressive-and-fee-preview` [integer]: preview of the regressive tax and fees due, in cents. ex: 3824 (= R$ 38.24)")
