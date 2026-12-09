package com.ecommerce.YourChoice.config;

import com.ecommerce.YourChoice.Entity.Product;
import com.ecommerce.YourChoice.Entity.category;
import com.ecommerce.YourChoice.Repository.CategoryRepository;
import com.ecommerce.YourChoice.Repository.ProductRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class DemoDataInitializer {
    @Bean
    ApplicationRunner seedCatalog(CategoryRepository categories, ProductRepository products) {
        return args -> {
            if (products.count() > 0) {
                return;
            }
            category home = findOrCreate(categories, "Home & Living");
            category style = findOrCreate(categories, "Style & Wear");
            category tech = findOrCreate(categories, "Everyday Tech");
            List<DemoProduct> catalog = List.of(
                    new DemoProduct("Form ceramic table lamp", "A warm sculptural lamp for a softer evening routine.", 89, 15, 24,
                            "https://images.unsplash.com/photo-1507473885765-e6ed057f782c?auto=format&fit=crop&w=1000&q=85", home),
                    new DemoProduct("Cloud cotton throw", "A breathable cotton throw woven for slow Sunday mornings.", 64, 10, 40,
                            "https://images.unsplash.com/photo-1600210492486-724fe5c67fb0?auto=format&fit=crop&w=1000&q=85", home),
                    new DemoProduct("Everyday leather tote", "A clean-lined carryall with room for all of your everyday essentials.", 118, 12, 18,
                            "https://images.unsplash.com/photo-1590874103328-eac38a683ce7?auto=format&fit=crop&w=1000&q=85", style),
                    new DemoProduct("Weekend runner", "Lightweight everyday trainers with a cushioned, all-day fit.", 96, 8, 30,
                            "https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&w=1000&q=85", style),
                    new DemoProduct("Studio wireless headphones", "Balanced wireless sound in a comfortable, minimal design.", 149, 10, 16,
                            "https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=1000&q=85", tech),
                    new DemoProduct("Arc portable speaker", "A compact speaker with rich sound for home and away.", 79, 5, 28,
                            "https://images.unsplash.com/photo-1608043152269-423dbba4e7e1?auto=format&fit=crop&w=1000&q=85", tech)
            );
            for (DemoProduct item : catalog) {
                Product product = new Product();
                product.setProductName(item.name());
                product.setDescription(item.description());
                product.setPrice(item.price());
                product.setDiscount(item.discount());
                product.setSpecialPrice(item.price() * (1 - item.discount() / 100));
                product.setQuantity(item.quantity());
                product.setImage(item.image());
                product.setCategory(item.category());
                products.save(product);
            }
        };
    }

    private category findOrCreate(CategoryRepository categories, String name) {
        category existing = categories.findByCategoryName(name);
        if (existing != null) {
            return existing;
        }
        category created = new category();
        created.setCategoryName(name);
        return categories.save(created);
    }

    private record DemoProduct(String name, String description, double price, double discount,
                               int quantity, String image, category category) {
    }
}