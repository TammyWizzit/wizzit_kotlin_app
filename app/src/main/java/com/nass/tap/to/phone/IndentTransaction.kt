package com.nass.tap.to.phone

object IndentTransaction {
    private val listeners= mutableMapOf<String, IndentTransactionListener>()

    fun registerListener(name: String, listener: IndentTransactionListener) {
        if (!listeners.containsKey(name)) {
            listeners[name] = listener
        }
    }

    fun end() {
        println("CHECKPOINT Ending transaction")
        for ((_,listener) in listeners) {
            listener.onTransactionEnd()
        }
    }
}