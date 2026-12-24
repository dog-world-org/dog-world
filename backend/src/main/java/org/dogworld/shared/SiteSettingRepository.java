package org.dogworld.shared;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

interface SiteSettingRepository extends JpaRepository<SiteSetting, String> {

    List<SiteSetting> findAllByOrderByKey();
}
