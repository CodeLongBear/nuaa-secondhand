package com.nuaa.secondhand;

import com.nuaa.secondhand.dto.Result;
import com.nuaa.secondhand.exception.BusinessException;
import com.nuaa.secondhand.service.MessageService;
import com.nuaa.secondhand.service.OrderService;
import com.nuaa.secondhand.utils.UserHolder;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.*;
import java.util.concurrent.*;
import java.util.function.IntFunction;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:orders;MODE=MySQL;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.rabbitmq.listener.simple.auto-startup=false",
    "spring.rabbitmq.dynamic=false"
})
class OrderFlowTest {
    @Autowired OrderService service;
    @Autowired JdbcTemplate db;
    @MockBean StringRedisTemplate redis;
    @MockBean MessageService messages;

    @BeforeEach
    void setup() {
        db.execute("DROP TABLE IF EXISTS tb_order");
        db.execute("DROP TABLE IF EXISTS tb_goods");
        db.execute("DROP TABLE IF EXISTS tb_user");
        db.execute("CREATE TABLE tb_goods(id BIGINT PRIMARY KEY, seller_id BIGINT, price DECIMAL, " +
                "status INT, stock INT, is_hot INT, deleted INT)");
        db.execute("CREATE TABLE tb_order(id BIGINT AUTO_INCREMENT PRIMARY KEY, order_no VARCHAR(40), " +
                "goods_id BIGINT, buyer_id BIGINT, seller_id BIGINT, price DECIMAL, reward_discount INT, status INT, " +
                "create_time TIMESTAMP, update_time TIMESTAMP)");
        db.execute("CREATE TABLE tb_user(id BIGINT PRIMARY KEY, student_no VARCHAR(20), nickname VARCHAR(50), " +
                "password VARCHAR(100), phone VARCHAR(20), avatar VARCHAR(255), school VARCHAR(100), " +
                "credit INT, reward INT, create_time TIMESTAMP, update_time TIMESTAMP, deleted INT)");
        db.update("INSERT INTO tb_goods VALUES(1, 99, 10, 1, 1, 0, 0), (2, 99, 15, 1, 5, 1, 0)");
        db.update("INSERT INTO tb_user VALUES(1, 'u1', 'user1', null, null, null, null, 0, 0, null, null, 0), " +
                "(99, 'u99', 'seller', null, null, null, null, 0, 0, null, null, 0)");
        db.execute("ALTER TABLE tb_goods ADD title VARCHAR(50) DEFAULT 'Book'");
        login(1);
    }

    static void login(int id) {
        UserHolder.saveUser(Map.of("id", id));
    }

    @AfterEach
    void clear() {
        UserHolder.removeUser();
    }

    int number(String sql) {
        return db.queryForObject(sql, Integer.class);
    }

    int race(IntFunction<Result> action) throws Exception {
        var pool = Executors.newFixedThreadPool(20);
        var start = new CyclicBarrier(20);
        List<Future<Boolean>> results = new ArrayList<>();
        try {
            for (int i = 1; i <= 20; i++) {
                int id = i;
                results.add(pool.submit(() -> {
                    try {
                        start.await(10, TimeUnit.SECONDS);
                        return action.apply(id).getSuccess();
                    } catch (Exception e) {
                        return false;
                    } finally {
                        UserHolder.removeUser();
                    }
                }));
            }
            int wins = 0;
            for (var result : results) if (result.get(20, TimeUnit.SECONDS)) wins++;
            return wins;
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void cancellationRestoresExactlyOnce() throws Exception {
        Long id = (Long) service.createOrder(1L).getData();
        assertEquals(1, race(i -> { login(1); return service.updateStatus(id, 4); }));
        assertEquals(1, number("SELECT stock FROM tb_goods WHERE id=1 AND status=1"));
        assertEquals(4, number("SELECT status FROM tb_order"));
    }

    @Test
    void cancelAndHandoverHaveOneWinner() throws Exception {
        Long id = (Long) service.createOrder(1L).getData();
        assertEquals(1, race(i -> {
            login(i % 2 == 0 ? 99 : 1);
            return service.updateStatus(id, i % 2 == 0 ? 2 : 4);
        }));
        assertEquals(number("SELECT status FROM tb_order") == 4 ? 1 : 0,
                number("SELECT stock FROM tb_goods WHERE id=1"));
    }

    @Test
    void limitedStock() throws Exception {
        assertEquals(5, race(i -> { login(i); return service.seckill(2L); }));
        assertEquals(5, number("SELECT COUNT(*) FROM tb_order"));
        assertEquals(0, number("SELECT stock FROM tb_goods WHERE id=2 AND status=2"));
    }

    @Test
    void hotRulesAndReorder() throws Exception {
        login(99);
        assertThrows(BusinessException.class, () -> service.seckill(2L));
        login(1);
        assertThrows(BusinessException.class, () -> service.createOrder(2L));
        assertThrows(BusinessException.class, () -> service.seckill(1L));
        assertEquals(1, race(i -> { login(1); return service.seckill(2L); }));
        assertTrue(service.updateStatus(1L, 4).getSuccess());
        assertTrue(service.seckill(2L).getSuccess());
        assertEquals(4, number("SELECT stock FROM tb_goods WHERE id=2"));
    }

    @Test
    void buyerAndSellerCompleteTrade() {
        Long id = (Long) service.createOrder(1L).getData();
        assertThrows(BusinessException.class, () -> service.updateStatus(id, 2));
        assertEquals(1, ((List<?>) service.myOrders(false, 1, 20).getData()).size());
        login(99);
        assertEquals(1, ((List<?>) service.myOrders(true, 1, 20).getData()).size());
        assertTrue(service.updateStatus(id, 2).getSuccess());
        assertThrows(BusinessException.class, () -> service.updateStatus(id, 3));
        login(1);
        assertTrue(service.updateStatus(id, 3).getSuccess());
        assertThrows(BusinessException.class, () -> service.updateStatus(id, 4));
    }

    @Test
    void insertFailureRollsBackStock() {
        db.execute("ALTER TABLE tb_order ADD CONSTRAINT reject_order CHECK (price < 0)");
        assertThrows(org.springframework.dao.DataAccessException.class, () -> service.seckill(2L));
        assertEquals(5, number("SELECT stock FROM tb_goods WHERE id=2"));
    }
}
