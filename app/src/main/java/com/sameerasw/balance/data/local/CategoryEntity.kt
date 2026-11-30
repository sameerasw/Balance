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
    // Absolute path of the icon copied into app storage; the first letter is shown when null.
    @ColumnInfo(name = "image_uri") val imageUri: String?,
    // ARGB; null falls back to a color picked from the name.
    @ColumnInfo(name = "color") val color: Int? = null,
)

fun CategoryEntity.toDomain(): Category =
    Category(
        id = id,
        name = name,
        type = TransactionType.valueOf(type),
        imageUri = imageUri,
        color = color,
    )

fun Category.toEntity(): CategoryEntity =
    CategoryEntity(
        id = id,
        name = name,
        type = type.name,
        imageUri = imageUri,
        color = color,
    )
