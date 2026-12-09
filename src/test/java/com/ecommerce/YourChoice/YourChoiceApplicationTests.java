package com.ecommerce.YourChoice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class YourChoiceApplicationTests {
	@Autowired
	private MockMvc mockMvc;

	@Test
	void contextLoads() {
	}

	@Test
	void customerCanBrowseRegisterVerifyAndPlaceOrder() throws Exception {
		mockMvc.perform(get("/api/public/products"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data", hasSize(6)));

		mockMvc.perform(post("/api/auth/register")
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
						{"fullName":"Taylor Shopper","email":"taylor@example.test","password":"correct-horse-42"}
						"""))
				.andExpect(status().isCreated());

		MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
						{"email":"taylor@example.test","password":"correct-horse-42"}
						"""))
				.andExpect(status().isOk())
				.andReturn();
		String loginJson = loginResult.getResponse().getContentAsString();
		String code = com.fasterxml.jackson.databind.json.JsonMapper.builder().build()
				.readTree(loginJson).get("developmentCode").asText();

		MvcResult verifyResult = mockMvc.perform(post("/api/auth/verify")
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
						{"email":"taylor@example.test","code":"%s"}
						""".formatted(code)))
				.andExpect(status().isOk())
				.andReturn();
		String token = com.fasterxml.jackson.databind.json.JsonMapper.builder().build()
				.readTree(verifyResult.getResponse().getContentAsString()).get("accessToken").asText();

		MvcResult productsResult = mockMvc.perform(get("/api/public/products"))
				.andExpect(status().isOk())
				.andReturn();
		long productId = com.fasterxml.jackson.databind.json.JsonMapper.builder().build()
				.readTree(productsResult.getResponse().getContentAsString())
				.get("data").get(0).get("productId").asLong();

		mockMvc.perform(post("/api/orders")
					.header("Authorization", "Bearer " + token)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
						{"shippingAddress":"12 Garden Street, Springfield","paymentMethod":"COD","items":[{"productId":%d,"quantity":1}]}
						""".formatted(productId)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("PLACED"));

		mockMvc.perform(get("/api/orders").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)));
	}

}
