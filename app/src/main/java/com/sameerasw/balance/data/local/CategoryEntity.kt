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
    // Position within the Settings lists and the transaction carousel.
    @ColumnInfo(name = "sort_order", defaultValue = "0") val sortOrder: Int = 0,
    // Preset group's enum name, e.g. "BILLS"; null leaves the type ungrouped.
    @ColumnInfo(name = "group_name") val groupName: String? = null,
)

fun CategoryEntity.toDomain(): Category =
    Category(
        id = id,
        name = name,
        type = TransactionType.valueOf(type),
        imageUri = imageUri,
        color = color,
        sortOrder = sortOrder,
        groupName = groupName,
    )

fun Category.toEntity(): CategoryEntity =
    CategoryEntity(
        id = id,
        name = name,
        type = type.name,
        imageUri = imageUri,
        color = color,
        sortOrder = sortOrder,
        groupName = groupName,
    )
