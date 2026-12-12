package com.order_service.config;

import com.order_service.entity.Item;
import com.order_service.repository.ItemRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.util.List;

@Configuration
public class DataSeeder {

    // Adds sample catalog items on startup, only when the table is empty
    @Bean
    CommandLineRunner seedItems(ItemRepository itemRepository) {
        return args -> {
            if (itemRepository.count() > 0) {
                return;
            }
            itemRepository.saveAll(List.of(
                    item("iPhone 15", "999.00", 25),
                    item("Samsung Galaxy S24", "899.00", 30),
                    item("Google Pixel 8", "699.00", 20),
                    item("MacBook Air 13", "1199.00", 15),
                    item("Dell XPS 15", "1499.00", 10),
                    item("Sony WH-1000XM5 Headphones", "349.99", 40),
                    item("AirPods Pro", "249.00", 50),
                    item("Logitech MX Master 3 Mouse", "99.99", 60),
                    item("Mechanical Keyboard", "129.50", 35),
                    item("USB-C Charger 65W", "39.99", 100),
                    item("27-inch 4K Monitor", "429.00", 12),
                    item("Smart Watch Series 9", "399.00", 18)
            ));
        };
    }

    private Item item(String name, String price, int stock) {
        Item item = new Item();
        item.setName(name);
        item.setPrice(new BigDecimal(price));
        item.setStock(stock);
        return item;
    }
}
