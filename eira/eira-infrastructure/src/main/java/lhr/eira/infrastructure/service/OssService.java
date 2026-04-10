package lhr.eira.infrastructure.service;

import org.springframework.web.multipart.MultipartFile;

public interface OssService {

    /**
     * 上传文件
     *
     * @param file     文件
     * @param fileName 自定义文件名（包含路径）
     * @return 文件访问 URL
     */
    String uploadFile(MultipartFile file, String fileName);

    /**
     * 上传简历文件
     *
     * @param file     简历文件
     * @param candidateId 候选人ID
     * @return 简历文件访问路径
     */
    String uploadResume(MultipartFile file, Long candidateId);

    /**
     * 删除文件
     *
     * @param filePath 文件路径（相对路径）
     * @return 是否删除成功
     */
    boolean deleteFile(String filePath);

    /**
     * 获取文件访问 URL
     *
     * @param filePath 文件路径
     * @return 完整的访问 URL
     */
    String getFileUrl(String filePath);
}
