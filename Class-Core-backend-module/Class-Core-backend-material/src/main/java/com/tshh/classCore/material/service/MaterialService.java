package com.tshh.classCore.material.service;

import com.tshh.classCore.common.entity.PageEntity;
import cn.dev33.satoken.util.SaResult;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;
import java.time.LocalDateTime;
import com.tshh.classCore.material.entity.dto.MaterialDtos.*;
import com.tshh.classCore.material.entity.Material;

/**
 * 课程资料上传、访问、下载和删除业务。
 * 文件大小及扩展名策略在上传时校验；下载记录学习行为且不暴露内部存储路径。
 */
public interface MaterialService {
    SaResult materials(String courseId, Long pageNum, Long pageSize);

    SaResult upload(String courseId, MultipartFile file, String name, String visibility, Boolean downloadable);

    SaResult update(String materialId, Material request);

    SaResult replace(String materialId, MultipartFile file);

    SaResult delete(String materialId);

    ResponseEntity<Resource> download(String materialId);

    ResponseEntity<Resource> preview(String materialId);
}
