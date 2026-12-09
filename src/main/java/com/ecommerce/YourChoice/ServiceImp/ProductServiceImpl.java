package com.ecommerce.YourChoice.ServiceImp;

import com.ecommerce.YourChoice.DTO.ProductDTO;
import com.ecommerce.YourChoice.DTO.ProductOutPutDTO;
import com.ecommerce.YourChoice.DTO.ProductResponseDTO;
import com.ecommerce.YourChoice.Entity.Product;
import com.ecommerce.YourChoice.Entity.category;
import com.ecommerce.YourChoice.Exception.APIException;
import com.ecommerce.YourChoice.Exception.ResourceNotFoundException;
import com.ecommerce.YourChoice.Repository.CategoryRepository;
import com.ecommerce.YourChoice.Repository.ProductRepository;
import com.ecommerce.YourChoice.Service.FileService;
import com.ecommerce.YourChoice.Service.ProductService;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

@Service
public class ProductServiceImpl implements ProductService {

    @Autowired
    private ProductRepository prodRepo;

    @Autowired
    private CategoryRepository cateRepo;

    @Autowired
    private ModelMapper modelMapper;

    @Autowired
    private FileService fileService;

    @Value("${project.image}")
    private String path;

    @Override
    public String addProduct(String categoryId, ProductDTO product) {

        // Obtaining the category
        category existingCategory = cateRepo.findById(Long.parseLong(categoryId))
                .orElseThrow(() ->
                        new ResourceNotFoundException("category", "category id" , categoryId));

        // Convert product DTO into product Entity
        if (prodRepo.existsByProductNameIgnoreCase(product.getProductName())) {
            throw new APIException("Product already exist");
        }
        Product newProduct = modelMapper.map(product , Product.class);
        newProduct.setCategory(existingCategory);
        newProduct.setImage(product.getProductImage());
        double specialPrice = product.getPrice() * (1 - product.getDiscount() / 100.0);
        newProduct.setSpecialPrice(specialPrice);

        prodRepo.save(newProduct);

        return "New product have been created";
    }

    @Override
    public ProductResponseDTO getAllProducts(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder) {

        Pageable pageDetails = createPageable(pageNumber, pageSize, sortBy, sortOrder);

        Page<Product> productsPage = prodRepo.findAll(pageDetails);

        List<Product> products = productsPage.getContent();

        List<ProductOutPutDTO> output = products.stream()
                .map(this::toOutput)
                .toList();

        ProductResponseDTO response = new ProductResponseDTO();
        response.setData(output);
        response.setPageNumber(productsPage.getNumber());
        response.setPageSize(productsPage.getSize());
        response.setTotalElements((int) productsPage.getTotalElements());
        response.setTotalPages(productsPage.getTotalPages());
        response.setLastPage(productsPage.isLast());

        return response;
    }

    @Override
    public ProductResponseDTO getAllProductsById(String categoryId, Integer pageNumber, Integer pageSize, String sortBy, String sortOrder) {

        // Obtaining the category
        category existingCategory = cateRepo.findById(Long.parseLong(categoryId))
                .orElseThrow(() ->
                        new ResourceNotFoundException("category", "category id" , categoryId));

        Pageable pageDetails = createPageable(pageNumber, pageSize, sortBy, sortOrder);

        Page<Product> productsPage = prodRepo.findByCategoryOrderByProductName(existingCategory , pageDetails);

        // obtain all the product data by categoryId
        List<Product> products = productsPage.getContent();

        List<ProductOutPutDTO> output = products.stream()
            .map(this::toOutput)
                .toList();

        ProductResponseDTO response = new ProductResponseDTO();
        response.setData(output);
        response.setPageNumber(productsPage.getNumber());
        response.setPageSize(productsPage.getSize());
        response.setTotalElements((int) productsPage.getTotalElements());
        response.setTotalPages(productsPage.getTotalPages());
        response.setLastPage(productsPage.isLast());

        return response;
    }

    @Override
    public ProductResponseDTO getAllByKeyword(String keyword, Integer pageNumber, Integer pageSize, String sortBy, String sortOrder) {

        Pageable pageDetails = createPageable(pageNumber, pageSize, sortBy, sortOrder);

        Page<Product> productsPage = prodRepo.findByProductNameLikeIgnoreCase('%'+keyword+'%' , pageDetails);

        List<Product> products = productsPage.getContent();

        List<ProductOutPutDTO> output = products.stream()
            .map(this::toOutput)
                .toList();

        ProductResponseDTO response = new ProductResponseDTO();
        response.setData(output);
        response.setPageNumber(productsPage.getNumber());
        response.setPageSize(productsPage.getSize());
        response.setTotalElements((int) productsPage.getTotalElements());
        response.setTotalPages(productsPage.getTotalPages());
        response.setLastPage(productsPage.isLast());

        return response;
    }

    @Override
    public ProductOutPutDTO getProductById(Long productId) {
        Product product = prodRepo.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("product", "id", productId));
        return toOutput(product);
    }

    @Override
    public String updateProduct(ProductDTO productDTO, Long productId) {

        // first let us check product exists or not
        Optional<Product> isExistProduct = prodRepo.findById(productId);
        Product newProduct = isExistProduct.orElseThrow(() -> new ResourceNotFoundException("product" , "Product Id" , productId));

        // Convert dto into Entity
        newProduct.setProductName(productDTO.getProductName());
        newProduct.setDiscount(productDTO.getDiscount());
        newProduct.setDescription(productDTO.getDescription());
        newProduct.setQuantity(productDTO.getQuantity());
        newProduct.setPrice(productDTO.getPrice());
        newProduct.setImage(productDTO.getProductImage());
        double specialPrice = productDTO.getPrice() * (1 - productDTO.getDiscount() / 100.0);
        newProduct.setSpecialPrice(specialPrice);

        // saving the prduct
        prodRepo.save(newProduct);

        return "product updated successfully";
    }

    @Override
    public String deleteProduct(Long productId) {

        // Check whether the product exist
        prodRepo.findById(productId).orElseThrow(() -> new ResourceNotFoundException("Product ", "product Id", productId));

        // delete the product
        prodRepo.deleteById(productId);

        return "Product has been deleted successfully";

    }

    @Override
    public String updateProdImage(Long productID, MultipartFile image) throws IOException {

        Product product = prodRepo.findById(productID).orElseThrow(() -> new ResourceNotFoundException("Product","product id",productID));

        String fileName = fileService.uploadImage(path , image);

        product.setImage(fileName);

        prodRepo.save(product);

        return "image have been updated for the product";
    }


    private Pageable createPageable(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder) {
        int page = Math.max(0, pageNumber == null ? 0 : pageNumber);
        int size = Math.min(50, Math.max(1, pageSize == null ? 12 : pageSize));
        String allowedSort = List.of("productName", "price", "specialPrice", "discount", "quantity")
                .contains(sortBy) ? sortBy : "productName";
        Sort sort = "DESC".equalsIgnoreCase(sortOrder)
                ? Sort.by(allowedSort).descending() : Sort.by(allowedSort).ascending();
        return PageRequest.of(page, size, sort);
    }

    private ProductOutPutDTO toOutput(Product product) {
        ProductOutPutDTO output = new ProductOutPutDTO();
        output.setProductId(product.getProductId());
        output.setProductName(product.getProductName());
        output.setDescription(product.getDescription());
        output.setQuantity(product.getQuantity());
        output.setPrice(product.getPrice());
        output.setDiscount(product.getDiscount());
        output.setSpecialPrice(product.getSpecialPrice());
        output.setProductImage(product.getImage());
        if (product.getCategory() != null) {
            output.setCategoryId(product.getCategory().getCategoryId());
            output.setCategoryName(product.getCategory().getCategoryName());
        }
        return output;
    }
}
