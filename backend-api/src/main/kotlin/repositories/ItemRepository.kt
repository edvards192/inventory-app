package com.example.repositories

import com.example.database.ItemsTable
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import com.example.models.responses.ItemResponse
import com.example.database.StorageTable
import com.example.models.responses.StorageResponse
import com.example.database.ItemImagesTable
import com.example.database.ReordersTable
import com.example.models.responses.ItemImageResponse
import org.jetbrains.exposed.v1.core.eq
import com.example.models.requests.CreateItemRequest
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.update
import com.example.services.FileStorageService
import com.example.database.WarehousesTable
import com.example.models.responses.WarehouseResponse
import org.jetbrains.exposed.v1.core.JoinType
import com.example.models.requests.ReplaceStorageRequest
import org.jetbrains.exposed.v1.core.like
import org.jetbrains.exposed.v1.core.lowerCase
import java.time.LocalDateTime
import org.jetbrains.exposed.v1.core.SortOrder
import java.math.BigDecimal

// Visas datubāzes darbības ar precēm: preču nolasīšana un meklēšana, izveide, labošana, dzēšana
// ieskaitot preču attēlus, atlikumu noliktavās un noliktavu saraksta nolasīšanu.
class ItemRepository {
    // Vajadzīgs, lai, dzēšot preci vai attēlu, izdzēstu arī attēla failu no diska
    private val fileStorageService = FileStorageService()

    // Funkcija atgriež preces atlikumus visās noliktavās kopā ar noliktavas kodu un nosaukumu
    private fun getStorageByItemId(itemId: Int): List<StorageResponse> {
        
        // Savieno reorders tabulu ar warehouses tabulu, lai iegūtu noliktavas datus
        return StorageTable
            .join(
                WarehousesTable,
                joinType = JoinType.INNER,
                onColumn = StorageTable.warehouseId,
                otherColumn = WarehousesTable.id
            )
            .selectAll()
            .where {
                StorageTable.itemId eq itemId
            }
            // Katru rindu pārveido par atbildes objektu
            .map { row ->
                StorageResponse(
                    warehouseId = row[WarehousesTable.id],
                    warehouseCode = row[WarehousesTable.warehouseCode],
                    warehouseName = row[WarehousesTable.warehouseName],
                    count = row[StorageTable.count] 
                )
            }
    }
    // Atgriež preču sarakstu ar meklēšanu, kārtošanu, filtriem un lapošanu
    fun getAllItems(
        search: String = "",
        sort: String = "updatedDesc",
        stockFilter: String = "all",
        warehouseIds: List<Int> = emptyList(),
        minQuantity: Int? = null,
        maxQuantity: Int? = null,
        page: Int = 1,
        limit: Int = 25
        ): List<ItemResponse> {
        return transaction {

            var query = ItemsTable.selectAll()

            val safePage = page.coerceAtLeast(1)
            val safeLimit = limit.coerceIn(1, 100)
            val offset = (safePage - 1) * safeLimit

            if (search.isNotBlank()) {
                query = query.where {
                    ItemsTable.title.lowerCase() like "%${search.lowercase()}%"
                }
            }
            query = when (sort) {
                "nameAsc" -> query.orderBy(ItemsTable.title,SortOrder.ASC)
                "nameDesc" -> query.orderBy(ItemsTable.title,SortOrder.DESC)
                else -> query.orderBy(ItemsTable.updatedAt,SortOrder.DESC)
            }
            val filtered =
            query.map { row -> val id = row[ItemsTable.id]
                ItemResponse(
                    id = id,
                    title = row[ItemsTable.title],
                    ean = row[ItemsTable.ean],
                    description = row[ItemsTable.description],
                    price = row[ItemsTable.price]?.toDouble(),
                    reorderPoint = row[ItemsTable.reorderPoint],
                    createdAt = row[ItemsTable.createdAt].toString(),
                    updatedAt = row[ItemsTable.updatedAt].toString(),
                    storageLocations = getStorageByItemId(id),
                    images = getImagesByItemId(id).take(1)
                )
            }
            .filter { item -> warehouseIds.isEmpty() || item.storageLocations.any {
                    it.warehouseId in warehouseIds
                }
            }
            .filter { item -> val total =item.storageLocations.sumOf { it.count }
                (minQuantity == null || total >= minQuantity) && (maxQuantity == null || total <= maxQuantity)
            }
            .filter { item -> val total = item.storageLocations.sumOf { it.count }
                when (stockFilter) {
                    "inStock" ->
                        total > 0
                    "outOfStock" ->
                        total == 0
                    "lowStock" ->
                        total <= item.reorderPoint
                    else ->
                        true
                }
            }
            filtered
                .drop(offset)
                .take(safeLimit)
        }
    }
    // Atgriež visus preces attēlus sakārtotus pēc sortOrder
    private fun getImagesByItemId(itemId: Int): List<ItemImageResponse> {
        return ItemImagesTable
            .selectAll()
            .where { ItemImagesTable.itemId eq itemId }
            .orderBy(ItemImagesTable.sortOrder)
            .map { row ->
                ItemImageResponse(
                    id = row[ItemImagesTable.id],
                    url = row[ItemImagesTable.url],
                    sortOrder = row[ItemImagesTable.sortOrder]
                )
            }
    }
    // Atgriež vienu preci pēc ID, vai null, ja neeksistē
    fun getItemById(id: Int): ItemResponse? {
        return transaction {

            ItemsTable
                .selectAll()
                .where { ItemsTable.id eq id }
                .singleOrNull()
                ?.let { row ->

                    ItemResponse(
                        id = row[ItemsTable.id],
                        title = row[ItemsTable.title],
                        ean = row[ItemsTable.ean],
                        description = row[ItemsTable.description],
                        price = row[ItemsTable.price]?.toDouble(),
                        reorderPoint = row[ItemsTable.reorderPoint],
                        createdAt = row[ItemsTable.createdAt].toString(),
                        updatedAt = row[ItemsTable.updatedAt].toString(),
                        storageLocations = getStorageByItemId(id),
                        images = getImagesByItemId(id)
                    )
                }
        }
    }
    // Atgriež preci pēc EAN svītrkoda (izmanto skeneris), vai null, ja tāda nav
    fun getItemByEan(ean: String): ItemResponse? {
        return transaction {
            ItemsTable
                .selectAll()
                .where {
                    ItemsTable.ean eq ean
                }
                .singleOrNull()
                ?.let { row ->

                    val id = row[ItemsTable.id]

                    ItemResponse(
                        id = id,
                        title = row[ItemsTable.title],
                        ean = row[ItemsTable.ean],
                        description = row[ItemsTable.description],
                        price = row[ItemsTable.price]?.toDouble(),
                        reorderPoint = row[ItemsTable.reorderPoint],
                        createdAt = row[ItemsTable.createdAt].toString(),
                        updatedAt = row[ItemsTable.updatedAt].toString(),
                        storageLocations = getStorageByItemId(id),
                        images = getImagesByItemId(id)
                    )
                }
        }
    }
    // Pārbauda, vai EAN jau pieder kādai citai precei
    fun eanExists(ean: String, excludeItemId: Int? = null): Boolean {
        return transaction {
            ItemsTable
                .selectAll()
                .where { ItemsTable.ean eq ean }
                // Labojot preci, tās pašas preces EAN neskaita kā dublikātu
                .any { it[ItemsTable.id] != excludeItemId }
        }
    }
    // Izveido jaunu preci un atgriež tās ID
    fun createItem(request: CreateItemRequest, userId: Int): Int {
        return transaction {

            ItemsTable.insert { row ->

                row[ItemsTable.title] = request.title
                row[ItemsTable.ean] = request.ean
                row[ItemsTable.description] = request.description
                row[ItemsTable.price] = request.price?.let { BigDecimal.valueOf(it) }
                row[ItemsTable.reorderPoint] = request.reorderPoint
                row[ItemsTable.createdAt] = LocalDateTime.now()
                row[ItemsTable.updatedAt] = LocalDateTime.now()
                row[ItemsTable.createdBy] = userId
                row[ItemsTable.updatedBy] = userId
            }[ItemsTable.id]
        }
    }
    // Rediģē preces datus; atgriež false, ja prece nav atrasta
    fun updateItem(id: Int, request: CreateItemRequest, userId: Int): Boolean {

        return transaction {

            val updatedRows = ItemsTable.update({ ItemsTable.id eq id }) { row ->

                row[ItemsTable.title] = request.title
                row[ItemsTable.ean] = request.ean
                row[ItemsTable.description] = request.description
                row[ItemsTable.price] = request.price?.let { BigDecimal.valueOf(it) }
                row[ItemsTable.reorderPoint] = request.reorderPoint
                row[ItemsTable.updatedAt] = LocalDateTime.now()
                row[ItemsTable.updatedBy] = userId
            }
            // Ja neviena rinda netika mainīta, prece ar šo ID neeksistē
            updatedRows > 0
        }
    }
    // Dzēš preci kopā ar tās attēliem, atlikumiem un papildināšanas pasūtījumiem
    fun deleteItem(id: Int): Boolean {

    return transaction {
        val imageUrls =
            ItemImagesTable
                .selectAll()
                .where { ItemImagesTable.itemId eq id }
                .map { it[ItemImagesTable.url] }

            imageUrls.forEach { url ->
                fileStorageService.deleteFile(url)
            }

            ItemImagesTable.deleteWhere {
                ItemImagesTable.itemId eq id
            }

            StorageTable.deleteWhere {
                StorageTable.itemId eq id
            }

            ReordersTable.deleteWhere {
                ReordersTable.itemId eq id
            }

            ItemsTable.deleteWhere {
                ItemsTable.id eq id
            } > 0
        }
    }
    // Saglabā augšupielādētā attēla ceļu datubāzē
    fun addImage(
        itemId: Int,
        imageUrl: String,
        sortOrder: Int,
        userId: Int
        ) {
        transaction {
            ItemImagesTable.insert {

                it[ItemImagesTable.itemId] = itemId
                it[url] = imageUrl
                it[ItemImagesTable.sortOrder] = sortOrder
                it[ItemImagesTable.createdBy] = userId
            }
            // Atzīmē, ka prece ir mainīta
            ItemsTable.update({ ItemsTable.id eq itemId }) {
                it[ItemsTable.updatedAt] = LocalDateTime.now()
                it[ItemsTable.updatedBy] = userId
            }
        }
    }

    // Dzēš vienu attēlu no diska un datubāzes; false, ja attēls nav atrasts
    fun deleteImage(imageId: Int, userId: Int): Boolean {

    return transaction {

        val image =
            ItemImagesTable
                .selectAll()
                .where {
                    ItemImagesTable.id eq imageId
                }
                .singleOrNull()

        if (image == null) {
            return@transaction false
        }
        val imageUrl = image[ItemImagesTable.url]
        val itemId = image[ItemImagesTable.itemId]
        fileStorageService.deleteFile(imageUrl)
        val deleted = ItemImagesTable.deleteWhere {
                ItemImagesTable.id eq imageId
            } > 0
        // Ja izdzēsts, atzīmē, ka prece ir mainīta
        if (deleted) {
            ItemsTable.update(
                { ItemsTable.id eq itemId }
            ) {
                it[ItemsTable.updatedAt] = LocalDateTime.now()
                it[ItemsTable.updatedBy] = userId
            }
        }
        deleted
    }
    }
    // Atgriež visu noliktavu sarakstu
    fun getWarehouses(): List<WarehouseResponse> {
    return transaction {

        WarehousesTable
            .selectAll()
            .map { row ->

                WarehouseResponse(
                    id = row[WarehousesTable.id],
                    code = row[WarehousesTable.warehouseCode],
                    name = row[WarehousesTable.warehouseName]
                )
            }
        }
    } 
    
    // Aizstāj visus preces atlikumus ar jaunu sarakstu
    fun replaceStorage(itemId: Int,request: ReplaceStorageRequest,userId: Int) {
        transaction {
             // Izdzēš visus vecos preces atlikumus
            StorageTable.deleteWhere {
                StorageTable.itemId eq itemId
            }
            // Saglabā tikai tās noliktavas, kurās atlikums ir lielāks par 0
            request.storageLocations
                .filter {
                    it.count > 0
                }
                .forEach { storage ->
                    StorageTable.insert {
                        it[StorageTable.itemId] = itemId
                        it[warehouseId] = storage.warehouseId
                        it[count] = storage.count
                        it[StorageTable.updatedBy] = userId
                    }
                }
                // Atzīmē, ka prece ir mainīta
                ItemsTable.update({ ItemsTable.id eq itemId }) {
                    it[ItemsTable.updatedAt] = LocalDateTime.now()
                    it[ItemsTable.updatedBy] = userId
                }
        }
    }
}
