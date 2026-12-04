package com.example.inventarioindustrial.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.inventarioindustrial.data.usuariosPrueba

@Database(
    entities = [
        MaterialEntidad::class,
        MovimientoEntidad::class,
        UsuarioEntidad::class,
        SolicitudEntidad::class,
        SolicitudItemEntidad::class
    ],
    version = 2,
    exportSchema = false
)
abstract class InventarioBaseDatos : RoomDatabase() {

    abstract fun materialDao(): MaterialDao

    abstract fun movimientoDao(): MovimientoDao

    abstract fun usuarioDao(): UsuarioDao

    abstract fun solicitudDao(): SolicitudDao

    companion object {
        @Volatile
        private var INSTANCIA: InventarioBaseDatos? = null

        // Pasa la base de datos de la versión anterior a la nueva sin borrar lo guardado
        private val MIGRACION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE materiales ADD COLUMN remoteId TEXT")
                db.execSQL("ALTER TABLE materiales ADD COLUMN fotoRuta TEXT")
                db.execSQL("ALTER TABLE movimientos ADD COLUMN idUsuario INTEGER")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS usuarios (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "usuario TEXT NOT NULL, clave TEXT NOT NULL, nombre TEXT NOT NULL)"
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_usuarios_usuario ON usuarios (usuario)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS solicitudes (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "idUsuario INTEGER NOT NULL, fecha INTEGER NOT NULL, " +
                        "FOREIGN KEY(idUsuario) REFERENCES usuarios(id) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_solicitudes_idUsuario ON solicitudes (idUsuario)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS solicitud_items (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "idSolicitud INTEGER NOT NULL, codigo TEXT NOT NULL, descripcion TEXT NOT NULL, " +
                        "unidad TEXT NOT NULL, cantidad INTEGER NOT NULL, " +
                        "FOREIGN KEY(idSolicitud) REFERENCES solicitudes(id) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_solicitud_items_idSolicitud ON solicitud_items (idSolicitud)")
            }
        }

        fun obtenerBaseDatos(
            contexto: Context
        ): InventarioBaseDatos {

            return INSTANCIA ?: synchronized(this) {

                INSTANCIA ?: Room.databaseBuilder(
                    contexto.applicationContext,
                    InventarioBaseDatos::class.java,
                    "inventario_industrial_bd"
                )
                    .addMigrations(MIGRACION_1_2)
                    // Asegura que los usuarios de prueba existan
                    .addCallback(object : Callback() {
                        override fun onOpen(db: SupportSQLiteDatabase) {
                            for (u in usuariosPrueba) {
                                db.execSQL(
                                    "INSERT OR IGNORE INTO usuarios (id, usuario, clave, nombre) VALUES (?, ?, ?, ?)",
                                    arrayOf<Any>(u.id, u.usuario, u.clave, u.nombre)
                                )
                            }
                        }
                    })
                    .build()
                    .also {
                        INSTANCIA = it
                    }
            }
        }
    }
}
