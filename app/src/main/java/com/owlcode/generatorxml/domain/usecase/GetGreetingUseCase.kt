package com.owlcode.generatorxml.domain.usecase

import com.owlcode.generatorxml.data.repository.GreetingRepository
import javax.inject.Inject

class GetGreetingUseCase @Inject constructor(
    private val repository: GreetingRepository
) {
    suspend operator fun invoke(): String = repository.getGreeting()
}
