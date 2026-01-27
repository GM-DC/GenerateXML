package com.owlcode.generatorxml.data.repository

interface GreetingRepository {
    suspend fun getGreeting(): String
}
