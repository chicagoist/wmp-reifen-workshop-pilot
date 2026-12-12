package io.github.chicagoist.wmp.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomerDao {

    @Query("SELECT * FROM customers ORDER BY displayName COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers WHERE id = :id")
    suspend fun findById(id: String): CustomerEntity?

    /** ABORT, not REPLACE: an insert must never quietly overwrite an existing customer. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: CustomerEntity)

    @Update
    suspend fun update(entity: CustomerEntity)
}

@Dao
interface VehicleDao {

    @Query("SELECT * FROM vehicles WHERE customerId = :customerId ORDER BY createdAtUtc DESC")
    fun observeForCustomer(customerId: String): Flow<List<VehicleEntity>>

    @Query("SELECT * FROM vehicles WHERE id = :id")
    suspend fun findById(id: String): VehicleEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: VehicleEntity)
}
