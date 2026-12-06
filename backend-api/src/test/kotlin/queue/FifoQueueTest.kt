package com.example.queue

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FifoQueueTest {

    @Test
    fun UT_1_returnsElementsInTheOrderTheyWereAdded() {
        val queue = FifoQueue<Int>()
        queue.enqueue(1)
        queue.enqueue(2)
        queue.enqueue(3)

        assertEquals(1, queue.dequeue())
        assertEquals(2, queue.dequeue())
        assertEquals(3, queue.dequeue())
    }

    @Test
    fun UT_2_returnsNullWhenQueueIsEmpty() {
        val queue = FifoQueue<Int>()

        assertNull(queue.peek())
        assertNull(queue.dequeue())
        assertTrue(queue.isEmpty())
    }

    @Test
    fun UT_3_peekDoesNotRemoveTheFirstElement() {
        val queue = FifoQueue<Int>()
        queue.enqueue(10)
        queue.enqueue(20)

        assertEquals(10, queue.peek())
        assertEquals(10, queue.peek())
        assertEquals(2, queue.size())
        assertEquals(10, queue.dequeue())
    }

    @Test
    fun UT_4_sizeChangesWhenElementsAreAddedAndRemoved() {
        val queue = FifoQueue<Int>()
        assertEquals(0, queue.size())

        queue.enqueue(1)
        queue.enqueue(2)
        assertEquals(2, queue.size())
        assertFalse(queue.isEmpty())

        queue.dequeue()
        assertEquals(1, queue.size())

        queue.dequeue()
        assertEquals(0, queue.size())
        assertTrue(queue.isEmpty())
    }

    @Test
    fun UT_5_worksCorrectlyAfterBeingEmptied() {
        val queue = FifoQueue<Int>()
        queue.enqueue(1)
        queue.dequeue()

        queue.enqueue(2)
        queue.enqueue(3)

        assertEquals(2, queue.peek())
        assertEquals(2, queue.dequeue())
        assertEquals(3, queue.dequeue())
        assertNull(queue.dequeue())
    }
}
