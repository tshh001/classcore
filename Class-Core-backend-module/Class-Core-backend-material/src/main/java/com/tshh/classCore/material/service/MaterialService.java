package com.tshh.classCore.material.service;

import com.tshh.classCore.common.entity.PageEntity;
import cn.dev33.satoken.util.SaResult;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;
import java.time.LocalDateTime;
import com.tshh.classCore.material.entity.dto.MaterialDtos.*;

/**
 * TODO: 校验文件大小、类型、课程归属、可见范围和下载权限。
 * 下载成功后记录学习行为，不向客户端暴露内部存储路径。
 */
public interface MaterialService {
    SaResult materials(String courseId, Long pageNum, Long pageSize);

    SaResult upload(String courseId, MultipartFile file, String name, String visibility, Boolean downloadable);

    SaResult update(String materialId, MaterialUpdate request);

    SaResult replace(String materialId, MultipartFile file);

    SaResult delete(String materialId);

    ResponseEntity<Resource> download(String materialId);
}
