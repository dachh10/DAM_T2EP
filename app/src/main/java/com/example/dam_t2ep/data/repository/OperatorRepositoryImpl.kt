package com.example.dam_t2ep.data.repository

import com.example.dam_t2ep.data.local.dao.OperatorDao
import com.example.dam_t2ep.data.mapper.toDomain
import com.example.dam_t2ep.data.mapper.toEntity
import com.example.dam_t2ep.domain.model.Operator
import com.example.dam_t2ep.domain.repository.OperatorRepository

class OperatorRepositoryImpl(
    private val operatorDao: OperatorDao
) : OperatorRepository {
    override suspend fun insertOperator(operator: Operator) {
        operatorDao.insertOperator(operator.toEntity())
    }

    override suspend fun getOperatorByUsername(username: String): Operator? {
        return operatorDao.getOperatorByUsername(username)?.toDomain()
    }

    override suspend fun getOperatorById(id: Long): Operator? {
        return operatorDao.getOperatorById(id)?.toDomain()
    }
}