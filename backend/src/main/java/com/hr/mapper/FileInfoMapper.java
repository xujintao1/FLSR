package com.hr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hr.entity.FileInfo;
import org.apache.ibatis.annotations.*;
import java.util.List;
import java.util.Map;

@Mapper
public interface FileInfoMapper extends BaseMapper<FileInfo> {

    @Select("<script>" +
            "SELECT DISTINCT f.* FROM file_info f " +
            "LEFT JOIN file_permission p ON (p.target_type = 1 AND p.target_id = f.id) OR (p.target_type = 2 AND p.target_id = f.folder_id) " +
            "WHERE f.deleted = 0 AND f.status = 1" +
            "<if test='folderId != null'> AND f.folder_id = #{folderId}</if>" +
            "<if test='keyword != null and keyword != \"\"'> AND f.file_name LIKE CONCAT('%',#{keyword},'%')</if>" +
            "<if test='fileExt != null and fileExt != \"\"'> AND f.file_ext = #{fileExt}</if>" +
            " AND (f.uploader_id = #{userId} OR " +
            "      (p.grantee_type = 1 AND p.grantee_id = #{userId} AND p.can_view = 1) OR " +
            "      (p.grantee_type = 2 AND p.grantee_id = #{userDeptId} AND p.can_view = 1) OR " +
            "      (p.grantee_type = 3 AND p.grantee_id = #{userRoleId} AND p.can_view = 1) OR " +
            "      (p.grantee_type = 4 AND p.can_view = 1))" +
            " ORDER BY f.created_at DESC" +
            "</script>")
    IPage<FileInfo> pageFiles(Page<FileInfo> page,
                              @Param("folderId") Long folderId,
                              @Param("keyword") String keyword,
                              @Param("fileExt") String fileExt,
                              @Param("userId") Long userId,
                              @Param("userDeptId") Long userDeptId,
                              @Param("userRoleId") Long userRoleId);

    /**
     * 我的文件：根目录只查当前用户上传的文件；进入文件夹后，若是文件夹所有者则显示文件夹内所有文件
     */
    @Select("<script>" +
            "SELECT f.* FROM file_info f " +
            "WHERE f.deleted = 0 AND f.status = 1 AND (f.scope IS NULL OR f.scope = 1)" +
            "<if test='folderId != null'> AND f.folder_id = #{folderId}" +
            "  <if test='!isFolderOwner'> AND f.uploader_id = #{userId}</if>" +
            "</if>" +
            "<if test='folderId == null'>" +
            "  AND f.uploader_id = #{userId}" +
            "  <if test='(keyword == null or keyword == \"\") and (fileExt == null or fileExt == \"\")'> AND (f.folder_id IS NULL OR f.folder_id = 0)</if>" +
            "</if>" +
            "<if test='keyword != null and keyword != \"\"'> AND f.file_name LIKE CONCAT('%',#{keyword},'%')</if>" +
            "<if test='fileExt != null and fileExt != \"\"'> AND f.file_ext = #{fileExt}</if>" +
            " ORDER BY f.created_at DESC" +
            "</script>")
    IPage<FileInfo> pageMyFiles(Page<FileInfo> page,
                                @Param("userId") Long userId,
                                @Param("folderId") Long folderId,
                                @Param("keyword") String keyword,
                                @Param("fileExt") String fileExt,
                                @Param("isFolderOwner") boolean isFolderOwner);

    /**
     * 搜索增强：支持上传人、时间范围
     */
    @Select("<script>" +
            "SELECT f.* FROM file_info f " +
            "WHERE f.deleted = 0 AND f.status = 1" +
            "<if test='folderId != null'> AND f.folder_id = #{folderId}" +
            "  <if test='!isFolderOwner'> AND f.uploader_id = #{userId}</if>" +
            "</if>" +
            "<if test='folderId == null'> AND f.uploader_id = #{userId}</if>" +
            "<if test='keyword != null and keyword != \"\"'> AND f.file_name LIKE CONCAT('%',#{keyword},'%')</if>" +
            "<if test='fileExt != null and fileExt != \"\"'> AND f.file_ext = #{fileExt}</if>" +
            "<if test='uploaderName != null and uploaderName != \"\"'> AND f.uploader_name LIKE CONCAT('%',#{uploaderName},'%')</if>" +
            "<if test='startDate != null and startDate != \"\"'> AND f.created_at &gt;= #{startDate}</if>" +
            "<if test='endDate != null and endDate != \"\"'> AND f.created_at &lt;= #{endDate}</if>" +
            " ORDER BY f.created_at DESC" +
            "</script>")
    IPage<FileInfo> searchMyFiles(Page<FileInfo> page,
                                  @Param("userId") Long userId,
                                  @Param("folderId") Long folderId,
                                  @Param("keyword") String keyword,
                                  @Param("fileExt") String fileExt,
                                  @Param("uploaderName") String uploaderName,
                                  @Param("startDate") String startDate,
                                  @Param("endDate") String endDate,
                                  @Param("isFolderOwner") boolean isFolderOwner);

    @Select("SELECT * FROM file_info WHERE md5 = #{md5} AND deleted = 0 AND status = 1 LIMIT 1")
    FileInfo selectByMd5(String md5);

    @Select("SELECT * FROM file_info WHERE uploader_id = #{userId} AND deleted = 0 AND status = 1 " +
            "AND id NOT IN (SELECT d.target_id FROM file_share_dismiss d WHERE d.user_id = #{userId} AND d.target_type = 3) " +
            "ORDER BY updated_at DESC LIMIT #{limit}")
    List<FileInfo> selectRecentByUser(@Param("userId") Long userId, @Param("limit") int limit);

    @Select("SELECT f.* FROM file_info f " +
            "INNER JOIN file_favorite ff ON ff.target_type = 1 AND ff.target_id = f.id " +
            "WHERE ff.user_id = #{userId} AND f.deleted = 0 AND f.status = 1 ORDER BY ff.created_at DESC")
    List<FileInfo> selectFavoritesByUser(Long userId);

    @Select("SELECT * FROM file_info WHERE folder_id = #{folderId} AND deleted = 0 AND status = 2 ORDER BY updated_at DESC")
    List<FileInfo> selectTrashByFolder(Long folderId);

    @Update("UPDATE file_info SET view_count = view_count + 1 WHERE id = #{id}")
    void incrementViewCount(Long id);

    @Update("UPDATE file_info SET download_count = download_count + 1 WHERE id = #{id}")
    void incrementDownloadCount(Long id);

    /**
     * 共享给我的文件（排除已dismiss的）
     */
    @Select("<script>" +
            "SELECT DISTINCT f.* FROM file_info f " +
            "LEFT JOIN file_permission p ON p.target_type = 1 AND p.target_id = f.id " +
            "WHERE f.deleted = 0 AND f.status = 1 AND (f.scope IS NULL OR f.scope = 1) AND (" +
            "  (p.grantee_type = 1 AND p.grantee_id = #{oaUserId}) OR " +
            "  (p.grantee_type = 2 AND p.grantee_id = #{deptId}) OR " +
            "  p.grantee_type = 4" +
            ") AND f.uploader_id != #{localUserId} " +
            "AND f.id NOT IN (SELECT d.target_id FROM file_share_dismiss d WHERE d.user_id = #{localUserId} AND d.target_type = 1) " +
            "<if test='keyword != null and keyword != \"\"'> AND f.file_name LIKE CONCAT('%',#{keyword},'%')</if>" +
            "<if test='fileExt != null and fileExt != \"\"'> AND f.file_ext = #{fileExt}</if>" +
            "ORDER BY f.created_at DESC" +
            "</script>")
    IPage<FileInfo> pageSharedToUser(Page<FileInfo> page,
                                      @Param("oaUserId") Long oaUserId,
                                      @Param("deptId") Long deptId,
                                      @Param("localUserId") Long localUserId,
                                      @Param("keyword") String keyword,
                                      @Param("fileExt") String fileExt);

    /**
     * 查询共享文件夹下的文件（用户有文件夹权限即可查看其中的文件）
     */
    @Select("<script>" +
            "SELECT f.* FROM file_info f WHERE f.deleted = 0 AND f.status = 1 " +
            "AND f.folder_id = #{folderId}" +
            "<if test='keyword != null and keyword != \"\"'> AND f.file_name LIKE CONCAT('%',#{keyword},'%')</if>" +
            "<if test='fileExt != null and fileExt != \"\"'> AND f.file_ext = #{fileExt}</if>" +
            " ORDER BY f.created_at DESC" +
            "</script>")
    IPage<FileInfo> pageFilesInSharedFolder(Page<FileInfo> page, @Param("folderId") Long folderId,
                                            @Param("keyword") String keyword, @Param("fileExt") String fileExt);

    @Select("<script>" +
            "SELECT f.* FROM file_info f WHERE f.deleted = 0 AND f.status = 1 AND f.scope = 3 AND f.file_name != '.folder_keep'" +
            "<if test='companyFolder != null and companyFolder != \"\"'> AND f.storage_path LIKE CONCAT(#{companyFolder}, '/%') AND f.storage_path NOT LIKE CONCAT(#{companyFolder}, '/%/%')</if>" +
            "<if test='companyFolder == null or companyFolder == \"\"'> AND f.storage_path NOT LIKE CONCAT(#{defaultPrefix}, '/%/%')</if>" +
            "<if test='keyword != null and keyword != \"\"'> AND f.file_name LIKE CONCAT('%',#{keyword},'%')</if>" +
            "<if test='fileExt != null and fileExt != \"\"'> AND f.file_ext = #{fileExt}</if>" +
            " ORDER BY f.created_at DESC" +
            "</script>")
    IPage<FileInfo> pageCompanyFiles(Page<FileInfo> page, @Param("keyword") String keyword, @Param("fileExt") String fileExt,
                                     @Param("companyFolder") String companyFolder, @Param("defaultPrefix") String defaultPrefix);

    @Select("<script>" +
            "SELECT t.sub_name, t.file_count, t.total_size, t.latest_time," +
            " (SELECT ff.uploader_name FROM file_info ff WHERE ff.deleted = 0 AND ff.status = 1 AND ff.scope = 3" +
            "  AND ff.storage_path LIKE CONCAT(#{folderPath}, '/', t.sub_name, '/%')" +
            "  ORDER BY (ff.file_name = '.folder_keep') ASC, ff.created_at DESC LIMIT 1) as latest_uploader" +
            " FROM (SELECT SUBSTRING_INDEX(SUBSTRING(f.storage_path, CHAR_LENGTH(#{folderPath}) + 2), '/', 1) as sub_name," +
            "  COUNT(CASE WHEN f.file_name != '.folder_keep' THEN 1 END) as file_count," +
            "  COALESCE(SUM(CASE WHEN f.file_name != '.folder_keep' THEN f.file_size ELSE 0 END), 0) as total_size," +
            "  COALESCE(MAX(CASE WHEN f.file_name != '.folder_keep' THEN f.created_at ELSE NULL END)," +
            "           MAX(CASE WHEN f.file_name = '.folder_keep' THEN f.created_at ELSE NULL END)) as latest_time" +
            "  FROM file_info f WHERE f.deleted = 0 AND f.status = 1 AND f.scope = 3" +
            "  AND f.storage_path LIKE CONCAT(#{folderPath}, '/%/%')" +
            "  GROUP BY sub_name) t" +
            "</script>")
    List<Map<String, Object>> listCompanySubfolders(@Param("folderPath") String folderPath);

    /**
     * 分页查询部门文件（scope=2）
     * filterDeptFolder不为空时按MinIO目录路径筛选；否则管理员看全部，普通员工看自己部门
     */
    @Select("<script>" +
            "SELECT f.* FROM file_info f WHERE f.deleted = 0 AND f.status = 1 AND f.scope = 2 AND f.file_name != '.folder_keep'" +
            "<if test='filterDeptFolder != null and filterDeptFolder != \"\"'> AND f.storage_path LIKE CONCAT(#{filterDeptFolder}, '/%') AND f.storage_path NOT LIKE CONCAT(#{filterDeptFolder}, '/%/%')</if>" +
            "<if test='(filterDeptFolder == null or filterDeptFolder == \"\") and !isAdmin'> AND f.dept_id = #{deptId}</if>" +
            "<if test='keyword != null and keyword != \"\"'> AND f.file_name LIKE CONCAT('%',#{keyword},'%')</if>" +
            "<if test='fileExt != null and fileExt != \"\"'> AND f.file_ext = #{fileExt}</if>" +
            " ORDER BY f.created_at DESC" +
            "</script>")
    IPage<FileInfo> pageDeptFiles(Page<FileInfo> page, @Param("deptId") Long deptId,
                                  @Param("filterDeptFolder") String filterDeptFolder,
                                  @Param("keyword") String keyword, @Param("fileExt") String fileExt,
                                  @Param("isAdmin") boolean isAdmin);

    @Select("<script>" +
            "SELECT t.sub_name, t.file_count, t.total_size, t.latest_time," +
            " (SELECT ff.uploader_name FROM file_info ff WHERE ff.deleted = 0 AND ff.status = 1 AND ff.scope = 2" +
            "  AND ff.storage_path LIKE CONCAT(#{folderPath}, '/', t.sub_name, '/%')" +
            "  ORDER BY (ff.file_name = '.folder_keep') ASC, ff.created_at DESC LIMIT 1) as latest_uploader" +
            " FROM (SELECT SUBSTRING_INDEX(SUBSTRING(f.storage_path, CHAR_LENGTH(#{folderPath}) + 2), '/', 1) as sub_name," +
            "  COUNT(CASE WHEN f.file_name != '.folder_keep' THEN 1 END) as file_count," +
            "  COALESCE(SUM(CASE WHEN f.file_name != '.folder_keep' THEN f.file_size ELSE 0 END), 0) as total_size," +
            "  COALESCE(MAX(CASE WHEN f.file_name != '.folder_keep' THEN f.created_at ELSE NULL END)," +
            "           MAX(CASE WHEN f.file_name = '.folder_keep' THEN f.created_at ELSE NULL END)) as latest_time" +
            "  FROM file_info f WHERE f.deleted = 0 AND f.status = 1 AND f.scope = 2" +
            "  AND f.storage_path LIKE CONCAT(#{folderPath}, '/%/%')" +
            "  GROUP BY sub_name) t" +
            "</script>")
    List<Map<String, Object>> listDeptSubfolders(@Param("folderPath") String folderPath);


    /**
     * 分页查询回收站文件（status=2）
     * 管理员可看到自己删除的 + 所有scope=2/3的已删除文件；普通用户只看自己上传的
     */
    @Select("<script>" +
            "SELECT f.* FROM file_info f WHERE f.deleted = 0 AND f.status = 2 AND f.file_name != '.folder_keep'" +
            "<if test='!isAdmin'> AND f.uploader_id = #{userId}</if>" +
            "<if test='isAdmin'> AND (f.uploader_id = #{userId} OR f.scope IN (2, 3))</if>" +
            "<if test='trashPath != null and trashPath != \"\"'>" +
            " AND f.storage_path LIKE CONCAT(#{trashPath}, '/%')" +
            " AND f.storage_path NOT LIKE CONCAT(#{trashPath}, '/%/%')" +
            "</if>" +
            "<if test='trashPath == null or trashPath == \"\"'>" +
            " AND f.storage_path LIKE CONCAT(#{defaultPrefix}, '/%')" +
            " AND f.storage_path NOT LIKE CONCAT(#{defaultPrefix}, '/%/%')" +
            "</if>" +
            " ORDER BY f.updated_at DESC" +
            "</script>")
    IPage<FileInfo> pageTrash(Page<FileInfo> page,
                              @Param("userId") Long userId,
                              @Param("isAdmin") boolean isAdmin,
                              @Param("trashPath") String trashPath,
                              @Param("defaultPrefix") String defaultPrefix);

    @Select("<script>" +
            "SELECT t.sub_name, t.file_count, t.total_size, t.latest_time," +
            " (SELECT ff.uploader_name FROM file_info ff WHERE ff.deleted = 0 AND ff.status = 2" +
            "  <if test='!isAdmin'> AND ff.uploader_id = #{userId}</if>" +
            "  <if test='isAdmin'> AND (ff.uploader_id = #{userId} OR ff.scope IN (2, 3))</if>" +
            "  AND ff.storage_path LIKE CONCAT(#{folderPath}, '/', t.sub_name, '/%')" +
            "  ORDER BY (ff.file_name = '.folder_keep') ASC, ff.created_at DESC LIMIT 1) as latest_uploader" +
            " FROM (SELECT SUBSTRING_INDEX(SUBSTRING(f.storage_path, CHAR_LENGTH(#{folderPath}) + 2), '/', 1) as sub_name," +
            "  COUNT(CASE WHEN f.file_name != '.folder_keep' THEN 1 END) as file_count," +
            "  COALESCE(SUM(CASE WHEN f.file_name != '.folder_keep' THEN f.file_size ELSE 0 END), 0) as total_size," +
            "  COALESCE(MAX(CASE WHEN f.file_name != '.folder_keep' THEN f.created_at ELSE NULL END)," +
            "           MAX(CASE WHEN f.file_name = '.folder_keep' THEN f.created_at ELSE NULL END)) as latest_time" +
            "  FROM file_info f WHERE f.deleted = 0 AND f.status = 2" +
            "  <if test='!isAdmin'> AND f.uploader_id = #{userId}</if>" +
            "  <if test='isAdmin'> AND (f.uploader_id = #{userId} OR f.scope IN (2, 3))</if>" +
            "  AND f.storage_path LIKE CONCAT(#{folderPath}, '/%/%')" +
            "  GROUP BY sub_name) t" +
            "</script>")
    List<Map<String, Object>> listTrashSubfolders(@Param("folderPath") String folderPath,
                                                   @Param("userId") Long userId,
                                                   @Param("isAdmin") boolean isAdmin);

    /**
     * 统计用户已用存储空间
     */
    @Select("SELECT COALESCE(SUM(f.file_size), 0) FROM file_info f WHERE f.uploader_id = #{userId} AND f.deleted = 0")
    Long sumFileSizeByUser(@Param("userId") Long userId);
}
