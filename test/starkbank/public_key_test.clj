(ns starkbank.public-key-test
  (:use [clojure.test])
  (:require [clojure.string :as string]
            [starkbank.public-key :as public-key]
            [starkbank.utils.user :refer [set-project]]))

(set-project)

(deftest query-public-keys
  (testing "query without limit returns every key, newest first"
    (let [public-keys (vec (public-key/query))
          created (map :created public-keys)]
      (is (>= (count public-keys) 1))
      (doseq [key public-keys]
        (is (string/includes? (:content key) "BEGIN PUBLIC KEY"))
        (is (not (string/blank? (:created key)))))
      (is (= created (sort #(compare %2 %1) created)))))

  (testing "query with limit 1 makes a single request and matches the first key"
    (let [limited (vec (public-key/query {:limit 1}))]
      (is (= 1 (count limited)))
      (is (= (:content (first (public-key/query)))
             (:content (first limited))))))

  (testing "query with limit out of range is refused by the API"
    (let [error (try (doall (public-key/query {:limit 150}))
                     nil
                     (catch clojure.lang.ExceptionInfo e e))]
      (is (some? error))
      (is (= ["invalidLimit"] (map :code (:errors (ex-data error))))))))

(deftest page-public-keys
  (testing "page never repeats a key and returns at most the limit"
    (let [seen (loop [cursor nil
                      pages 0
                      seen #{}]
                 (if (>= pages 2)
                   seen
                   (let [result (public-key/page {:limit 1 :cursor cursor})
                         contents (map :content (:content result))]
                     (is (<= (count (:content result)) 1))
                     (is (every? #(not (contains? seen %)) contents))
                     (if (:cursor result)
                       (recur (:cursor result) (inc pages) (into seen contents))
                       (into seen contents)))))]
      (is (>= (count seen) 1)))))
