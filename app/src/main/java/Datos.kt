package com.ariesmax.huellas

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

// Cada fila de la tabla es un recuerdo sellado
@Entity(tableName = "recuerdos")
data class Recuerdo(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val emoji: String,
    val lugar: String,
    val categoria: String,
    val fecha: Long,        // momento de la visita en milisegundos
    val nota: String,
    val latitud: Double,
    val longitud: Double,
    val foto: String? = null   // nombre del archivo de la foto
)

// Colecciones creadas por el usuario
@Entity(tableName = "colecciones")
data class Coleccion(@PrimaryKey val nombre: String)

// Qué lugares hay dentro de cada colección
@Entity(tableName = "coleccion_lugar", primaryKeys = ["coleccion", "lugar"])
data class ColeccionLugar(val coleccion: String, val lugar: String)

// Lugares a los que todavía quieres ir
@Entity(tableName = "pendientes")
data class Pendiente(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val latitud: Double,
    val longitud: Double
)

@Dao
interface ColeccionDao {
    @Query("SELECT * FROM colecciones ORDER BY nombre")
    fun observarColecciones(): Flow<List<Coleccion>>

    @Query("SELECT * FROM coleccion_lugar")
    fun observarEnlaces(): Flow<List<ColeccionLugar>>

    @Query("SELECT * FROM pendientes ORDER BY id DESC")
    fun observarPendientes(): Flow<List<Pendiente>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun crear(coleccion: Coleccion)

    @Delete
    suspend fun borrar(coleccion: Coleccion)

    @Query("DELETE FROM coleccion_lugar WHERE coleccion = :nombre")
    suspend fun vaciar(nombre: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun agregar(enlace: ColeccionLugar)

    @Delete
    suspend fun quitar(enlace: ColeccionLugar)

    @Insert
    suspend fun agregarPendiente(pendiente: Pendiente)

    @Query("DELETE FROM pendientes WHERE id = :id")
    suspend fun quitarPendiente(id: Long)
}

@Dao
interface RecuerdoDao {
    @Query("SELECT * FROM recuerdos ORDER BY fecha DESC")
    fun observarTodos(): Flow<List<Recuerdo>>

    @Insert
    suspend fun insertar(recuerdo: Recuerdo)

    @Delete
    suspend fun borrar(recuerdo: Recuerdo)
}

// Agrega la columna de la foto sin borrar los sellos ya guardados
private val MIGRACION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE recuerdos ADD COLUMN foto TEXT")
    }
}

private val MIGRACION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS colecciones (nombre TEXT NOT NULL, PRIMARY KEY(nombre))")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS coleccion_lugar " +
                "(coleccion TEXT NOT NULL, lugar TEXT NOT NULL, PRIMARY KEY(coleccion, lugar))"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS pendientes (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "nombre TEXT NOT NULL, latitud REAL NOT NULL, longitud REAL NOT NULL)"
        )
    }
}

@Database(
    entities = [Recuerdo::class, Coleccion::class, ColeccionLugar::class, Pendiente::class],
    version = 3,
    exportSchema = false
)
abstract class BaseHuellas : RoomDatabase() {
    abstract fun recuerdos(): RecuerdoDao
    abstract fun colecciones(): ColeccionDao

    companion object {
        @Volatile
        private var instancia: BaseHuellas? = null

        fun obtener(contexto: Context): BaseHuellas =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    contexto.applicationContext,
                    BaseHuellas::class.java,
                    "huellas.db"
                ).addMigrations(MIGRACION_1_2, MIGRACION_2_3).build().also { instancia = it }
            }
    }
}
