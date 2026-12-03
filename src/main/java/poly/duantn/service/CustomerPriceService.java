package poly.duantn.service;

import poly.duantn.dto.CustomerPriceRequest;
import poly.duantn.dto.CustomerPriceResponse;

import java.util.List;
import java.util.UUID;

public interface CustomerPriceService {

    List<CustomerPriceResponse> getCustomerPrices(UUID customerId, UUID inventoryId);

    CustomerPriceResponse getCustomerPriceById(UUID id);

    CustomerPriceResponse resolvePrice(UUID customerId, UUID inventoryId);

    CustomerPriceResponse createCustomerPrice(CustomerPriceRequest request);

    CustomerPriceResponse updateCustomerPrice(UUID id, CustomerPriceRequest request);

    CustomerPriceResponse upsertCustomerPrice(CustomerPriceRequest request);

    void deleteCustomerPrice(UUID id);
}
