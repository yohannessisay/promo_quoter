package com.promoquoter.repository;

import com.promoquoter.entity.IdempotencyKey;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
class IdempotencyKeyRepositoryTest {
    
    @Autowired
    private TestEntityManager entityManager;
    
    @Autowired
    private IdempotencyKeyRepository idempotencyKeyRepository;
    
    @Test
    void testSaveAndFindByKeyValue() {
        // Given
        UUID orderId = UUID.randomUUID();
        IdempotencyKey key = new IdempotencyKey("test-key-123", orderId);
        
        // When
        IdempotencyKey savedKey = idempotencyKeyRepository.save(key);
        entityManager.flush();
        
        // Then
        assertNotNull(savedKey.getId());
        Optional<IdempotencyKey> foundKey = idempotencyKeyRepository.findByKeyValue("test-key-123");
        assertTrue(foundKey.isPresent());
        assertEquals(orderId, foundKey.get().getOrderId());
        assertEquals("test-key-123", foundKey.get().getKeyValue());
    }
    
    @Test
    void testFindByKeyValueNotFound() {
        // When
        Optional<IdempotencyKey> foundKey = idempotencyKeyRepository.findByKeyValue("non-existent-key");
        
        // Then
        assertFalse(foundKey.isPresent());
    }
    
    @Test
    void testFindValidByKeyValue() {
        // Given
        UUID orderId = UUID.randomUUID();
        IdempotencyKey validKey = new IdempotencyKey("valid-key", orderId);
        validKey.setExpiresAt(LocalDateTime.now().plusHours(1));
        
        IdempotencyKey expiredKey = new IdempotencyKey("expired-key", orderId);
        expiredKey.setExpiresAt(LocalDateTime.now().minusHours(1));
        
        entityManager.persist(validKey);
        entityManager.persist(expiredKey);
        entityManager.flush();
        
        // When
        Optional<IdempotencyKey> foundValidKey = idempotencyKeyRepository.findValidByKeyValue(
            "valid-key", LocalDateTime.now()
        );
        Optional<IdempotencyKey> foundExpiredKey = idempotencyKeyRepository.findValidByKeyValue(
            "expired-key", LocalDateTime.now()
        );
        
        // Then
        assertTrue(foundValidKey.isPresent());
        assertFalse(foundExpiredKey.isPresent());
    }
    
    @Test
    void testDeleteExpiredKeys() {
        // Given
        UUID orderId = UUID.randomUUID();
        
        IdempotencyKey validKey = new IdempotencyKey("valid-key", orderId);
        validKey.setExpiresAt(LocalDateTime.now().plusHours(1));
        
        IdempotencyKey expiredKey1 = new IdempotencyKey("expired-key-1", orderId);
        expiredKey1.setExpiresAt(LocalDateTime.now().minusHours(1));
        
        IdempotencyKey expiredKey2 = new IdempotencyKey("expired-key-2", orderId);
        expiredKey2.setExpiresAt(LocalDateTime.now().minusHours(2));
        
        entityManager.persist(validKey);
        entityManager.persist(expiredKey1);
        entityManager.persist(expiredKey2);
        entityManager.flush();
        
        // When
        int deletedCount = idempotencyKeyRepository.deleteExpiredKeys(LocalDateTime.now());
        entityManager.flush();
        
        // Then
        assertEquals(2, deletedCount);
        assertTrue(idempotencyKeyRepository.findByKeyValue("valid-key").isPresent());
        assertFalse(idempotencyKeyRepository.findByKeyValue("expired-key-1").isPresent());
        assertFalse(idempotencyKeyRepository.findByKeyValue("expired-key-2").isPresent());
    }
    
    @Test
    void testExistsByKeyValueAndOrderIdNot() {
        // Given
        UUID orderId1 = UUID.randomUUID();
        UUID orderId2 = UUID.randomUUID();
        
        IdempotencyKey key = new IdempotencyKey("test-key", orderId1);
        entityManager.persist(key);
        entityManager.flush();
        
        // When & Then
        assertFalse(idempotencyKeyRepository.existsByKeyValueAndOrderIdNot("test-key", orderId1));
        assertTrue(idempotencyKeyRepository.existsByKeyValueAndOrderIdNot("test-key", orderId2));
        assertFalse(idempotencyKeyRepository.existsByKeyValueAndOrderIdNot("non-existent-key", orderId2));
    }
    
    @Test
    void testUniqueConstraintOnKeyValue() {
        // Given
        UUID orderId1 = UUID.randomUUID();
        UUID orderId2 = UUID.randomUUID();
        
        IdempotencyKey key1 = new IdempotencyKey("duplicate-key", orderId1);
        IdempotencyKey key2 = new IdempotencyKey("duplicate-key", orderId2);
        
        // When & Then
        entityManager.persist(key1);
        entityManager.flush();
        
        // This should throw an exception due to unique constraint
        assertThrows(Exception.class, () -> {
            entityManager.persist(key2);
            entityManager.flush();
        });
    }
    
    @Test
    void testKeyValueLength() {
        // Given
        String longKey = "a".repeat(300); // Exceeds 255 character limit
        IdempotencyKey key = new IdempotencyKey(longKey, UUID.randomUUID());
        
        // When & Then
        assertThrows(Exception.class, () -> {
            entityManager.persist(key);
            entityManager.flush();
        });
    }
}