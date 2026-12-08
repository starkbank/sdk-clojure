(ns starkbank.utils.signature
  (:require [starkbank.utils.parse :refer [json-to-map transform-keys-to-kebab]]
            [starkbank.utils.rest :refer [get-public-keys]])
  (:import [com.starkbank.ellipticcurve Ecdsa PublicKey Signature]
           [com.starkbank.ellipticcurve.utils ByteString]))


(defn signed-by-stark?
  "Whether any public key the API lists right now verifies the signature."
  [content signature user]
  (let [stark-signature (Signature/fromBase64 (ByteString. (.getBytes signature)))]
    (boolean (some #(Ecdsa/verify content stark-signature (PublicKey/fromPem %)) (get-public-keys user)))))

(defn verify-signature
  [content signature user ]
  (if (signed-by-stark? content signature user)
    (:event (transform-keys-to-kebab (json-to-map content)))
    (throw (IllegalArgumentException. "Provided signature and content do not match Stark Bank public key")))
  )
