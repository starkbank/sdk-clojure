(ns starkbank.fixed-investment-log-test
  (:use [clojure.test])
  (:require [starkbank.fixed-investment.log :as log]
            [starkbank.utils.fixed-investment-fixture :as fixture]
            [starkbank.utils.user :refer [set-project]]))

(set-project)

(deftest query-fixed-investment-logs-by-investment-ids
  (testing "query fixed investment logs by investment ids"
    ; the sample comes from page so that a connect timeout raises instead of ending an empty stream
    (let [result (fixture/retry-read
                  #(let [ids (vec (distinct (map (fn [listed] (get-in listed [:investment :id]))
                                                 (:content (log/page {:limit 10})))))]
                     {:ids ids
                      :logs (vec (log/query {:limit 50 :investment-ids ids}))}))]
      (is (> (count (:ids result)) 0))
      (is (> (count (:logs result)) 0))
      (doseq [item (:logs result)]
        (is (map? (:investment item)))
        (is (some #{(get-in item [:investment :id])} (:ids result)))
        (is (string? (:created item)))))))

(deftest query-fixed-investment-logs-withdrawn-amounts
  (testing "transaction-amount of a withdrawn log"
    ; page instead of query: the core stream asks for a second page with limit 0 when limit is a multiple of 100
    (let [logs (fixture/retry-read #(:content (log/page {:limit 100})))
          withdrawn (first (filter #(= "withdrawn" (:type %)) logs))]
      (if (nil? withdrawn)
        (println "no withdrawn log in the last 100 logs, skipping")
        (let [taxes (reduce + 0 (map :amount (:taxes withdrawn)))]
          (is (some? (:transaction-id withdrawn)))
          (is (= (:transaction-amount withdrawn)
                 (- (+ (:withdrawn-invested-amount withdrawn) (:yield-amount withdrawn)) taxes))))))))

(deftest page-fixed-investment-logs
  (testing "page fixed investment logs"
    (let [ids (fixture/retry-read #(fixture/page-ids log/page {:limit 2} 2))]
      (is (> (count ids) 0))
      (is (= (count ids) (count (set ids)))))))

(deftest get-fixed-investment-log
  (testing "get a fixed investment log"
    (let [pairs (fixture/retry-read
                 #(vec (for [listed (:content (log/page {:limit 1}))]
                         [listed (log/get (:id listed))])))]
      (is (> (count pairs) 0))
      (doseq [[listed item] pairs]
        (is (= (:id listed) (:id item)))
        (is (map? (:investment item)))))))

(deftest get-fixed-investment-log-invalid-id
  (testing "get a fixed investment log with an invalid id"
    (let [errors (fixture/retry-read #(fixture/input-errors (fn [] (log/get "123"))))]
      (is (fixture/input-error? errors) (str "expected an API input error, got " (pr-str errors))))))
