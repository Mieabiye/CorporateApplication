package org.example

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.util.concurrent.atomic.AtomicInteger

object HikariLoadTest {

    @JvmStatic
    fun main(args: Array<String>) {

        runBlocking {

            println("====================================")
            println("HIKARICP CONNECTION POOL LOAD TEST")
            println("====================================")

            val successfulQueries = AtomicInteger(0)
            val failedQueries = AtomicInteger(0)

            val startTime = System.currentTimeMillis()

            try {
                DatabaseFactory.database

                val jobs = (1..100).map { queryNumber ->

                    async(Dispatchers.IO) {

                        try {
                            transaction(DatabaseFactory.database) {
                                exec("SELECT 1") {
                                    it.next()
                                    it.getInt(1)
                                }
                            }

                            successfulQueries.incrementAndGet()

                            println("Query $queryNumber completed successfully")

                        } catch (e: Exception) {

                            failedQueries.incrementAndGet()

                            println(
                                "Query $queryNumber failed: ${e.message}"
                            )
                        }
                    }
                }

                jobs.awaitAll()

            } finally {

                val endTime = System.currentTimeMillis()
                val duration = endTime - startTime

                println()
                println("========== LOAD TEST RESULTS ==========")
                println("Total queries: 100")
                println("Successful queries: ${successfulQueries.get()}")
                println("Failed queries: ${failedQueries.get()}")
                println("Execution time: $duration ms")
                println("=======================================")

                DatabaseFactory.close()
            }
        }
    }
}