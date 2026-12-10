package poly.duantn.service;

import poly.duantn.dto.PublicCatalogItemResponse;

import java.util.List;
import java.util.UUID;

public interface PublicCatalogService {

    /**
     * Lấy danh sách sản phẩm Public Catalog theo từ khóa
     */
    List<PublicCatalogItemResponse> getPublicCatalog(String keyword);

    /**
     * Lấy chi tiết sản phẩm Public Catalog theo ID
     */
    PublicCatalogItemResponse getCatalogItem(UUID id);
}
