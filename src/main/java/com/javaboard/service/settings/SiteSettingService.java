package com.javaboard.service.settings;

import com.javaboard.dto.settings.SiteSettingResponse;
import com.javaboard.repository.settings.SiteSettingRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SiteSettingService {

    private final SiteSettingRepository repository;

    public SiteSettingService(SiteSettingRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<SiteSettingResponse> findAll() {
        return repository.findAll(Sort.by("settingKey")).stream()
                .map(setting -> new SiteSettingResponse(setting.getSettingKey(), setting.getSettingValue(),
                        setting.getValueType(), setting.getDescription(), setting.getUpdatedAt()))
                .toList();
    }
}
