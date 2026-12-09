package com.tshh.classCore.material.service.impl;

import com.tshh.classCore.common.entity.PageEntity;
import cn.dev33.satoken.util.SaResult;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;
import java.time.LocalDateTime;
import com.tshh.classCore.material.entity.dto.MaterialDtos.*;
import com.tshh.classCore.material.service.MaterialService;
import com.tshh.classCore.common.exception.FeatureNotImplementedException;
import org.springframework.stereotype.Service;

@Service
public class MaterialServiceImpl implements MaterialService {
    @Override
    public SaResult materials(String courseId, Long pageNum, Long pageSize) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult upload(String courseId, MultipartFile file, String name, String visibility, Boolean downloadable) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult update(String materialId, MaterialUpdate request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult replace(String materialId, MultipartFile file) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult delete(String materialId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public ResponseEntity<Resource> download(String materialId) {
        throw new FeatureNotImplementedException();
    }
}
