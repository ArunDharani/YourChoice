package com.ecommerce.YourChoice;

import com.ecommerce.YourChoice.DTO.ProductDTO;
import com.ecommerce.YourChoice.Entity.Product;
import com.ecommerce.YourChoice.Entity.category;
import com.ecommerce.YourChoice.Repository.CategoryRepository;
import com.ecommerce.YourChoice.Repository.ProductRepository;
import com.ecommerce.YourChoice.Service.FileService;
import com.ecommerce.YourChoice.ServiceImp.ProductServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProductServiceImplTest {
    private ProductRepository products;
    private CategoryRepository categories;
    private ProductServiceImpl service;

    @BeforeEach
    void setUp() {
        products = mock(ProductRepository.class);
        categories = mock(CategoryRepository.class);
        service = new ProductServiceImpl();
        ReflectionTestUtils.setField(service, "prodRepo", products);
        ReflectionTestUtils.setField(service, "cateRepo", categories);
        ReflectionTestUtils.setField(service, "modelMapper", new ModelMapper());
        ReflectionTestUtils.setField(service, "fileService", mock(FileService.class));
    }

    @Test
    void createsProductWithDiscountedPriceAndCategory() {
        category home = new category();
        home.setCategoryId(4L);
        home.setCategoryName("Home & Living");
        when(categories.findById(4L)).thenReturn(Optional.of(home));
        when(products.existsByProductNameIgnoreCase("Desk lamp")).thenReturn(false);
        when(products.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.addProduct("4", new ProductDTO("Desk lamp", "/images/lamp.jpg", 8, 100.0, 15.0,
                "A thoughtful lamp for a warm reading corner."));

        var saved = org.mockito.ArgumentCaptor.forClass(Product.class);
        verify(products).save(saved.capture());
        assertEquals(home, saved.getValue().getCategory());
        assertEquals("/images/lamp.jpg", saved.getValue().getImage());
        assertEquals(85.0, saved.getValue().getSpecialPrice());
    }

    @Test
    void searchClampsPaginationAndMapsProductImage() {
        category category = new category();
        category.setCategoryId(4L);
        category.setCategoryName("Home & Living");
        Product product = new Product();
        product.setProductId(12L);
        product.setProductName("Desk lamp");
        product.setPrice(100.0);
        product.setSpecialPrice(85.0);
        product.setQuantity(8);
        product.setImage("/images/lamp.jpg");
        product.setCategory(category);
        when(products.findByProductNameLikeIgnoreCase(eq("%lamp%"), any(PageRequest.class)))
                .thenReturn(new PageImpl<>(List.of(product)));

        var response = service.getAllByKeyword("lamp", -1, 200, "unknown", "DESC");

        assertEquals(1, response.getData().size());
        assertEquals("/images/lamp.jpg", response.getData().getFirst().getProductImage());
        assertEquals(85.0, response.getData().getFirst().getSpecialPrice());
        assertEquals(1, response.getTotalElements());
    }
}