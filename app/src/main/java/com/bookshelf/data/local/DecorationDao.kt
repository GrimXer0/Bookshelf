package com.bookshelf.data.local

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import com.bookshelf.domain.model.Decoration
import com.bookshelf.domain.model.DecorationKind
import kotlinx.coroutines.flow.Flow

/** A decoration placed on the shelf by the user. */
@Entity(tableName = "decorations")
data class DecorationEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    /** [DecorationKind] name. */
    val kind: String = DecorationKind.PLANT.name,
    /** Which shelf tab this decoration belongs to. */
    @ColumnInfo(defaultValue = "TO_READ")
    val shelfTab: String = "TO_READ",
    /** Global shelf order; shared with books. */
    @ColumnInfo(defaultValue = "0")
    val position: Int = 0,
    /** Which shelf row (0 = top, 1 = middle, 2 = bottom, …) this decoration sits on. */
    @ColumnInfo(defaultValue = "0")
    val shelfIndex: Int = 0,
    /** Exact horizontal placement in dp from the left edge of the shelf (-1f = auto-layout). */
    @ColumnInfo(defaultValue = "-1")
    val offsetXdp: Float = -1f,
    @ColumnInfo(defaultValue = "0")
    val createdAt: Long = System.currentTimeMillis(),
)

fun DecorationEntity.toDomain(): Decoration = Decoration(
    id = id,
    kind = DecorationKind.fromName(kind),
    shelfTab = shelfTab,
    position = position,
    shelfIndex = shelfIndex,
    offsetXdp = offsetXdp,
    createdAt = createdAt,
)

fun Decoration.toEntity(): DecorationEntity = DecorationEntity(
    id = id,
    kind = kind.name,
    shelfTab = shelfTab,
    position = position,
    shelfIndex = shelfIndex,
    offsetXdp = offsetXdp,
    createdAt = if (createdAt > 0L) createdAt else System.currentTimeMillis(),
)

@Dao
interface DecorationDao {

    @Query("SELECT * FROM decorations ORDER BY position ASC")
    fun observeAll(): Flow<List<DecorationEntity>>

    @Query("SELECT * FROM decorations WHERE id = :id")
    suspend fun getById(id: Long): DecorationEntity?

    @Query("SELECT COALESCE(MAX(position), -1) FROM decorations")
    suspend fun maxPosition(): Int

    @Insert
    suspend fun insert(decoration: DecorationEntity): Long

    @Update
    suspend fun update(decoration: DecorationEntity)

    @Delete
    suspend fun delete(decoration: DecorationEntity)
}