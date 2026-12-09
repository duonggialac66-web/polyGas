package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.StorefrontSetting;

@Repository
public interface StorefrontSettingRepository extends JpaRepository<StorefrontSetting, String> {
}
