package com.ecommerce.YourChoice.DTO;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductDTO {
    @NotBlank
    @Size(max = 160)
    private String productName;
    private String productImage;
    @NotNull
    @Min(0)
    private Integer quantity;
    @NotNull
    @DecimalMin("0.01")
    private Double price;
    @NotNull
    @DecimalMin("0.0")
    @DecimalMax("90.0")
    private Double discount;
    @NotBlank
    @Size(min = 20, max = 2000)
    private String description;
}
