package com.sameerasw.balance.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.domain.model.TransactionType

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "name") val name: String,
    // Stored by enum name, same as transactions.
    @ColumnInfo(name = "type") val type: String,
    // Reserved for custom icons; the first letter of the name is shown until one is set.
    @ColumnInfo(name = "image_uri") val imageUri: String?,
)

fun CategoryEntity.toDomain(): Category =
    Category(
        id = id,
        name = name,
        type = TransactionType.valueOf(type),
        imageUri = imageUri,
    )

fun Category.toEntity(): CategoryEntity =
    CategoryEntity(
        id = id,
        name = name,
        type = type.name,
        imageUri = imageUri,
    )
