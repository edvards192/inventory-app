package com.example.repositories

import com.example.models.User
import com.example.database.UsersTable
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

// Lietotāju meklēšana datubāzē pēc ID vai e-pasta, ko izmanto autentifikācijā.
class UserRepository {

    // Atrod lietotāju pēc ID, lai pārbaudītu, vai tokena īpašnieks joprojām eksistē
    fun findById(id: Int): User? = transaction {
        UsersTable.selectAll().where { UsersTable.id eq id }.singleOrNull()?.let { row ->
            // Ja lietotājs nav atrasts, atgriež null
            User(
                id = row[UsersTable.id],
                name = row[UsersTable.name],
                surname = row[UsersTable.surname],
                email = row[UsersTable.email],
                passwordHash = row[UsersTable.passwordHash],
                createdAt = row[UsersTable.createdAt]
            )
        }
    }
    // Atrod lietotāju pēc e-pasta, kad veic pieteikšanos
    fun findByEmail(email: String): User? {
        return transaction {
            UsersTable
                .selectAll()
                .where { UsersTable.email eq email }
                // Datubāzes rindu pārveido par User objektu
                .map { row ->
                    User(
                        id = row[UsersTable.id],
                        name = row[UsersTable.name],
                        surname = row[UsersTable.surname],
                        email = row[UsersTable.email],
                        passwordHash = row[UsersTable.passwordHash],
                        createdAt = row[UsersTable.createdAt]
                    )
                }
                .singleOrNull() // E-pasts ir unikāls, tāpēc rezultāts ir viens vai neviens
        }
    }
}
