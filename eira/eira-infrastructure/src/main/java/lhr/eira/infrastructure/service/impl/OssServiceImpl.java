package lhr.eira.infrastructure.service.impl;

import com.aliyun.oss.OSS;
import com.aliyun.oss.common.utils.BinaryUtil;
import com.aliyun.oss.model.DeleteObjectsRequest;
import com.aliyun.oss.model.ObjectMetadata;
import lhr.eira.infrastructure.config.oss.OssProperties;
import lhr.eira.infrastructure.service.OssService;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Date;
import java.util.UUID;

@Service
public class OssServiceImpl implements OssService {

    private final OSS ossClient;
    private final OssProperties ossProperties;

    public OssServiceImpl(OSS ossClient, OssProperties ossProperties) {
        this.ossClient = ossClient;
        this.ossProperties = ossProperties;
    }

    @Override
    public String uploadFile(MultipartFile file, String fileName) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("文件不能为空");
        }

        String originalFilename = file.getOriginalFilename();
        String extension = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        }

        // 生成唯一文件名
        String uniqueFileName = fileName + "_" + UUID.randomUUID().toString().replace("-", "") + extension;

        try (InputStream inputStream = file.getInputStream()) {
            ObjectMetadata metadata = new ObjectMetadata();
            metadata.setContentType(file.getContentType());
            metadata.setContentLength(file.getSize());

            ossClient.putObject(ossProperties.getBucketName(), uniqueFileName, inputStream, metadata);

            return getFileUrl(uniqueFileName);
        } catch (IOException e) {
            throw new RuntimeException("文件上传失败: " + e.getMessage(), e);
        }
    }

    @Override
    public String uploadResume(MultipartFile file, Long candidateId) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("简历文件不能为空");
        }

        // 简历存储路径：resumes/{candidateId}/{uuid}.{ext}
        String originalFilename = file.getOriginalFilename();
        String extension = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        }

        String fileName = "resumes/" + candidateId + "/" + UUID.randomUUID().toString().replace("-", "") + extension;

        return uploadFile(file, fileName);
    }

    @Override
    public boolean deleteFile(String filePath) {
        if (filePath == null || filePath.isEmpty()) {
            return false;
        }

        // 如果传入的是完整 URL，提取路径部分
        String objectName = extractObjectName(filePath);

        try {
            ossClient.deleteObject(ossProperties.getBucketName(), objectName);
            return true;
        } catch (Exception e) {
            throw new RuntimeException("文件删除失败: " + e.getMessage(), e);
        }
    }

    @Override
    public String getFileUrl(String filePath) {
        if (filePath == null || filePath.isEmpty()) {
            return null;
        }

        // 如果传入的是完整 URL，直接返回
        if (filePath.startsWith("http")) {
            return filePath;
        }

        // 生成带过期时间的签名 URL
        String objectName = filePath;
        Date expiration = new Date(System.currentTimeMillis() + 365L * 24 * 60 * 60 * 1000); // 1年有效期

        try {
            URL url = ossClient.generatePresignedUrl(ossProperties.getBucketName(), objectName, expiration);
            return url != null ? url.toString() : null;
        } catch (Exception e) {
            throw new RuntimeException("获取文件 URL 失败: " + e.getMessage(), e);
        }
    }

    /**
     * 从完整 URL 中提取 OSS 对象名
     */
    private String extractObjectName(String url) {
        if (url == null || url.isEmpty()) {
            return null;
        }

        try {
            URL urlObj = URI.create(url).toURL();
            String path = urlObj.getPath();
            // 路径格式：/{bucketName}/{objectName}
            if (path.startsWith("/")) {
                path = path.substring(1);
            }
            // 移除 bucketName 部分
            int bucketIndex = path.indexOf("/");
            if (bucketIndex > 0) {
                return path.substring(bucketIndex + 1);
            }
            return path;
        } catch (Exception e) {
            // 如果解析失败，假设传入的就是 objectName
            return url;
        }
    }
}
