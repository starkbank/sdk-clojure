(ns starkbank.boleto-customer-test
  (:use [clojure.test])
  (:require [starkbank.boleto-customer :as customer]
            [starkbank.utils.user :refer [set-project]]))

(set-project)

(defn- first-customer []
  (first (take 1 (customer/query {:limit 3}))))

(defn- error-code [f]
  (try
    (f)
    nil
    (catch clojure.lang.ExceptionInfo e
      (-> (ex-data e) :errors first :code))))

(deftest query-boleto-customer
  (testing "query boleto customer by tax id"
    (let [first-one (first-customer)
          customers (take 10 (customer/query {:tax-id (:tax-id first-one) :limit 10}))]
      (is (every? #(= (:tax-id first-one) (:tax-id %)) customers))
      (is (some #(= (:id first-one) (:id %)) customers)))))

(deftest page-boleto-customer
  (testing "page boleto customer by tax id"
    (let [first-one (first-customer)
          customers (:content (customer/page {:tax-id (:tax-id first-one) :limit 10}))]
      (is (every? #(= (:tax-id first-one) (:tax-id %)) customers))
      (is (some #(= (:id first-one) (:id %)) customers)))))

(deftest page-boleto-customer-cursor
  (testing "page boleto customer following the cursor"
    (let [first-page (customer/page {:limit 2})
          second-page (customer/page {:limit 2 :cursor (:cursor first-page)})
          ids (map :id (concat (:content first-page) (:content second-page)))]
      (is (= (count ids) (count (set ids)))))))

(deftest get-boleto-customer
  (testing "get boleto customer"
    (let [listed (first (:content (customer/page {:limit 1})))
          fetched (customer/get (:id listed))]
      (is (= (:id listed) (:id fetched)))
      (is (= (:name listed) (:name fetched)))
      (is (= (:tax-id listed) (:tax-id fetched)))
      (is (some? (:charge-count fetched))))))

(deftest get-invalid-boleto-customer
  (testing "get unknown boleto customer"
    (is (= "invalidCustomer" (error-code #(customer/get "0"))))))
