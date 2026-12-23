package com.skinlog.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.skinlog.app.domain.DayLog
import com.skinlog.app.domain.Ingredient
import com.skinlog.app.domain.IngredientGroup
import com.skinlog.app.domain.Period
import com.skinlog.app.domain.ProductCategory
import com.skinlog.app.domain.ProductInfo
import com.skinlog.app.domain.SkinType
import com.skinlog.app.domain.Usage

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val skinType: SkinType = SkinType.NORMAL,
    /** Comma separated Concern names. */
    val concerns: String = "",
    /** Comma separated ingredient names. */
    val sensitivities: String = "",
    val notes: String = ""
)

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val brand: String = "",
    val category: ProductCategory = ProductCategory.OTHER,
    val ingredientsText: String = "",
    val notes: String = "",
    val barcode: String = "",
    val archived: Boolean = false
) {
    fun toInfo() = ProductInfo(id, name, category, ingredientsText)
}

@Entity(
    tableName = "routine_steps",
    foreignKeys = [
        ForeignKey(entity = ProfileEntity::class, parentColumns = ["id"], childColumns = ["profileId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = ProductEntity::class, parentColumns = ["id"], childColumns = ["productId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index(value = ["profileId", "period", "productId"], unique = true), Index("productId")]
)
data class RoutineStepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val productId: Long,
    val period: Period,
    val position: Int
)

@Entity(
    tableName = "usage",
    foreignKeys = [
        ForeignKey(entity = ProfileEntity::class, parentColumns = ["id"], childColumns = ["profileId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = ProductEntity::class, parentColumns = ["id"], childColumns = ["productId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index(value = ["profileId", "productId", "date", "period"], unique = true), Index("productId")]
)
data class UsageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val productId: Long,
    val date: Long,
    val period: Period
) {
    fun toUsage() = Usage(productId, date, period)
}

@Entity(
    tableName = "journal",
    foreignKeys = [ForeignKey(entity = ProfileEntity::class, parentColumns = ["id"], childColumns = ["profileId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["profileId", "date"], unique = true)]
)
data class JournalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val date: Long,
    val acne: Int = 0,
    val irritation: Int = 0,
    val dryness: Int = 0,
    val oiliness: Int = 0,
    val notes: String = ""
) {
    fun toLog() = DayLog(date, acne, irritation, dryness, oiliness)
}

@Entity(
    tableName = "photos",
    foreignKeys = [ForeignKey(entity = ProfileEntity::class, parentColumns = ["id"], childColumns = ["profileId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("profileId")]
)
data class PhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val date: Long,
    val fileName: String,
    val area: String = "",
    val note: String = ""
)

@Entity(tableName = "ingredients", indices = [Index(value = ["name"], unique = true)])
data class IngredientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val group: IngredientGroup = IngredientGroup.OTHER,
    val description: String = "",
    val caution: String = "",
    /** Newline separated. */
    val aliases: String = "",
    val custom: Boolean = false
) {
    fun toDomain() = Ingredient(name, group, description, caution, aliases.split('\n').filter { it.isNotBlank() })
}
