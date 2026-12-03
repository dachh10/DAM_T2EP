package com.example.dam_t2ep.domain.repository

import com.example.dam_t2ep.domain.model.Operator

interface OperatorRepository {
    suspend fun insertOperator(operator: Operator)
    suspend fun getOperatorByUsername(username: String): Operator?
    suspend fun getOperatorById(id: Long): Operator?
}