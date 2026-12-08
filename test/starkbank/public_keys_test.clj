(ns starkbank.public-keys-test
  "Offline suite for signature verification against every Stark Bank public key.
  core-clojure's fetch is stubbed with the /public-key replies, so key parsing
  and signature checks run for real with no credentials or network."
  (:require [cheshire.core :as cheshire]
            [clojure.test :refer [deftest is testing]]
            [core-clojure.utils.request :as request]
            [starkbank.corporate-purchase :as corporate-purchase]
            [starkbank.event :as event])
  (:import (com.starkbank.ellipticcurve Ecdsa PrivateKey)))

(def ^:private content "{\"event\": {\"id\": \"5656565656565656\"}}")


(defn- public-pem [private-key]
  (.toPem (.publicKey private-key)))

(defn- sign [private-key]
  (str (.toBase64 (Ecdsa/sign content private-key))))

(defn- server
  "Returns the sent-queries atom, the served-keys atom and a core-clojure fetch
  stand-in that lists the served keys."
  [private-keys]
  (let [sent (atom [])
        served (atom private-keys)]
    [sent served (fn [_host _sdk-version _user _method path _payload query & _]
                   (swap! sent conj [path query])
                   {:status 200
                    :content (cheshire/generate-string
                              {:publicKeys (mapv (fn [k] {:content (public-pem k)}) @served)})})]))

(defn- parse-event [signature]
  (try
    (event/parse content signature {})
    (catch IllegalArgumentException _
      :rejected)))


(deftest a-signature-from-the-second-key-is-accepted
  (let [signers [(PrivateKey.) (PrivateKey.)]
        [sent _ fetch] (server signers)]
    (with-redefs [request/fetch fetch]
      (testing "the event is parsed after one fetch"
        (is (= "5656565656565656" (:id (parse-event (sign (second signers))))))
        (is (= 1 (count @sent))))
      (testing "the request asks for ten keys"
        (is (= ["public-key" {:limit 10}] (first @sent)))))))

(deftest an-older-key-removed-from-the-api-is-rejected
  (let [signers [(PrivateKey.) (PrivateKey.)]
        [_ served fetch] (server signers)]
    (with-redefs [request/fetch fetch]
      (parse-event (sign (second signers)))
      (reset! served [(first signers)])
      (is (= :rejected (parse-event (sign (second signers))))))))

(deftest no-matching-key-is-rejected
  (let [[_ _ fetch] (server [(PrivateKey.) (PrivateKey.)])]
    (with-redefs [request/fetch fetch]
      (is (= :rejected (parse-event (sign (PrivateKey.))))))))

(deftest an-empty-list-is-rejected
  (let [[_ _ fetch] (server [])]
    (with-redefs [request/fetch fetch]
      (is (= :rejected (parse-event (sign (PrivateKey.))))))))

(deftest corporate-purchase-accepts-a-signature-from-the-second-key
  (let [signers [(PrivateKey.) (PrivateKey.)]
        [_ _ fetch] (server signers)]
    (with-redefs [request/fetch fetch]
      (is (= {:event {:id "5656565656565656"}}
             (corporate-purchase/parse content (sign (second signers)) {}))))))
