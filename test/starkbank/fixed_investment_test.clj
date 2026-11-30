(ns starkbank.fixed-investment-test
  (:use [clojure.test])
  (:require [starkbank.fixed-investment :as fixed-investment]
            [starkbank.utils.fixed-investment-fixture :as fixture]
            [starkbank.utils.user :refer [set-project]])
  (:import [java.time LocalDate]))

(set-project)

(defn- assert-input-error [errors]
  (is (fixture/input-error? errors) (str "expected an API input error, got " (pr-str errors))))

(deftest create-fixed-investments
  (testing "create a fixed investment"
    (def investments (fixed-investment/create [(fixture/new-investment 100000)]))
    (is (= 1 (count investments)))
    (doseq [investment investments]
      (is (some? (:id investment)))
      (is (= 100000 (:nominal-amount investment)))
      (is (contains? #{"processing" "active"} (:status investment)))
      (is (string? (:due investment)))
      (is (string? (:created investment))))))

(deftest create-fixed-investment-below-minimum
  (testing "create a fixed investment below the minimum"
    (assert-input-error (fixture/input-errors #(fixed-investment/create [(fixture/new-investment 99999)])))))

(deftest query-fixed-investments-after-before
  (testing "query fixed investments between two dates"
    (def before (LocalDate/now))
    (def after (.minusDays before 30))
    (def investments (fixture/retry-read
                      #(vec (fixed-investment/query {:limit 10
                                                     :after (str after)
                                                     :before (str before)}))))
    (doseq [investment investments]
      (def created (LocalDate/parse (subs (:created investment) 0 10)))
      (is (not (.isBefore created after)))
      (is (not (.isAfter created (.plusDays before 1)))))))

(deftest query-fixed-investments-status-list
  (testing "query fixed investments by a list of status"
    (def status ["active" "voided"])
    (def investments (fixture/retry-read #(vec (fixed-investment/query {:limit 10 :status status}))))
    (doseq [investment investments]
      (is (some #{(:status investment)} status)))))

(deftest page-fixed-investments
  (testing "page fixed investments"
    (def ids (fixture/retry-read #(fixture/page-ids fixed-investment/page {:limit 2} 2)))
    (is (> (count ids) 0))
    (is (= (count ids) (count (set ids))))))

(deftest get-fixed-investment
  (testing "get a fixed investment"
    ; the sample comes from page so that a connect timeout raises instead of ending an empty stream
    (def pairs (fixture/retry-read
                #(vec (for [listed (:content (fixed-investment/page {:limit 1}))]
                        [listed (fixed-investment/get (:id listed))]))))
    (is (> (count pairs) 0))
    (doseq [[listed investment] pairs]
      (is (= (:id listed) (:id investment)))
      (is (string? (:updated investment))))))

(deftest get-fixed-investment-invalid-id
  (testing "get a fixed investment with an invalid id"
    (assert-input-error (fixture/retry-read #(fixture/input-errors (fn [] (fixed-investment/get "123")))))))

(deftest patch-fixed-investment-partial
  (testing "withdraw part of a fixed investment"
    (def investment (fixture/create-active-investment 200000))
    (def patched (fixed-investment/patch [(fixture/withdrawal (:id investment) 100000)]))
    (is (= 1 (count patched)))
    (is (= (:id investment) (:id (first patched))))
    (is (= 100000 (:amount (first patched))))
    (is (= "active" (:status (first patched))))))

(deftest patch-fixed-investment-full
  (testing "withdraw a whole fixed investment"
    (def investment (fixture/create-active-investment 100000))
    (def patched (fixed-investment/patch [(fixture/withdrawal (:id investment) 0)]))
    (is (= (:id investment) (:id (first patched))))
    (is (= "voided" (:status (fixture/wait-for-status (:id investment) "voided"))))))

(deftest patch-fixed-investments-full-multiple
  (testing "withdraw two fixed investments in one request"
    (def created (fixed-investment/create [(fixture/new-investment 100000) (fixture/new-investment 100000)]))
    (def ids (mapv :id created))
    (is (= 2 (count ids)))
    (doseq [id ids]
      (fixture/wait-for-status id "active"))
    (def patched (fixed-investment/patch (mapv #(fixture/withdrawal % 0) ids)))
    (is (= (set ids) (set (map :id patched))))
    (doseq [id ids]
      (fixture/wait-for-status id "voided"))))

(deftest patch-fixed-investment-remaining-below-minimum
  (testing "withdraw leaving less than the minimum in the investment"
    (def investment (fixture/create-active-investment 100000))
    (assert-input-error (fixture/input-errors #(fixed-investment/patch [(fixture/withdrawal (:id investment) 50000)])))
    (is (= (:amount investment) (:amount (fixed-investment/get (:id investment)))))))

(deftest patch-fixed-investment-withdrawn-below-minimum
  (testing "withdraw less than the minimum"
    (def investment (fixture/create-active-investment 200000))
    (def remaining (- (:amount investment) 50000))
    (assert-input-error (fixture/input-errors #(fixed-investment/patch [(fixture/withdrawal (:id investment) remaining)])))
    (is (= (:amount investment) (:amount (fixed-investment/get (:id investment)))))))

(deftest patch-fixed-investment-invalid-id
  (testing "withdraw from an invalid id"
    (assert-input-error (fixture/input-errors #(fixed-investment/patch [(fixture/withdrawal "123" 0)])))))
