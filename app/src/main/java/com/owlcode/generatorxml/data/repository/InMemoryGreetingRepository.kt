package com.owlcode.generatorxml.data.repository

class InMemoryGreetingRepository : GreetingRepository {
    override suspend fun getGreeting(): String {
        return "Hola Mundo"
    }
}
