package com.example.database

import com.example.models.ReorderStatus
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.javatime.datetime
import org.jetbrains.exposed.v1.javatime.CurrentDateTime


// Datubāzes shēma: visas tabulas un to kolonnas, kas definētas ar Exposed ORM.
// Katrs objekts atbilst vienai PostgreSQL tabulai

// Preces tabula, satur informāciju par precēm noliktavā 
object ItemsTable : Table("items") {

    val id = integer("id").autoIncrement()
    val title = varchar("title", 255)
    val ean = char("ean", 13)
    val description = text("description").nullable()
    val price = decimal("price", precision = 10, scale = 2).nullable()
    val reorderPoint = integer("reorder_point").default(0)
    val createdAt = datetime("created_at")
    val updatedAt = datetime("updated_at")
    val createdBy = integer("created_by")
        .references(UsersTable.id)
    val updatedBy = integer("updated_by")
        .references(UsersTable.id)

    override val primaryKey = PrimaryKey(id)
}

// Preces atlikums konkrētā noliktavā (sasaista preci ar noliktavu)
object StorageTable : Table("storage") {

    val id = integer("id").autoIncrement()
    val itemId = integer("item_id")
        .references(ItemsTable.id)
    val warehouseId = integer("warehouse_id")
        .references(WarehousesTable.id)
    val count = integer("count")
    val updatedBy = integer("updated_by")
        .references(UsersTable.id)
    override val primaryKey = PrimaryKey(id)
}

// Fiziskās noliktavas
object WarehousesTable : Table("warehouses") {

    val id = integer("id").autoIncrement()
    val warehouseCode = varchar("warehouse_code", 20)
    val warehouseName = varchar("warehouse_name", 255)
    override val primaryKey = PrimaryKey(id)
}

// Precei pievienotie attēli un to secība galerijā
object ItemImagesTable : Table("item_images") {

    val id = integer("id").autoIncrement()
    val itemId = integer("item_id") references ItemsTable.id
    val url = text("url")
    val sortOrder = integer("sort_order")
    val createdBy = integer("created_by")
        .references(UsersTable.id)
    override val primaryKey = PrimaryKey(id)
}
// Preču papildināšanas tabula
object ReordersTable : Table("reorders") {

    val id = integer("id").autoIncrement()
    val itemId = integer("item_id")
        .references(ItemsTable.id)
    val quantity = integer("quantity")
    val status = enumerationByName("status", 20, ReorderStatus::class)
        .default(ReorderStatus.WAITING)
    val createdAt = datetime("created_at")
        .defaultExpression(CurrentDateTime)
    val completedAt = datetime("completed_at").nullable()
    val createdBy = integer("created_by")
        .references(UsersTable.id)

    override val primaryKey = PrimaryKey(id)
}

// Lietotāju informācija
object UsersTable : Table("users") {
    val id = integer("id").autoIncrement()
    val name = varchar("name", 100)
    val surname = varchar("surname", 100)
    val email = varchar("email", 255).uniqueIndex()
    val passwordHash = varchar("password_hash", 255) // bycript paroles jaucējkods
    val createdAt = datetime("created_at").defaultExpression(CurrentDateTime)
    override val primaryKey = PrimaryKey(id)
}
