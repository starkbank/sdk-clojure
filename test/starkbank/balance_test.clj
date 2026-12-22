(ns starkbank.balance-test
  (:use [clojure.test])
  (:require [starkbank.balance]
            [starkbank.utils.user :refer [set-project starkbank-api-client]]))

(deftest get-balance
  (testing "get balance"
    (set-project)
    (def balance (starkbank.balance/get))
    (is (number? balance))))

(deftest get-balance-with-api-client
  (testing "get balance with an api-client passed as the user"
    (is (number? (starkbank.balance/get @starkbank-api-client)))))
