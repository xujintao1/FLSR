package com.hr.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hr.entity.FileFolder;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface FileFolderMapper extends BaseMapper<FileFolder> {

    @Select("SELECT f.*, (SELECT COUNT(*) FROM file_info fi WHERE fi.folder_id = f.id AND fi.deleted = 0 AND fi.status = 1) AS file_count " +
            "FROM file_folder f WHERE f.parent_id = #{parentId} AND f.deleted = 0 ORDER BY f.sort_no, f.created_at")
    List<FileFolder> selectByParentId(Long parentId);

    @Select("<script>" +
            "SELECT DISTINCT f.*, (SELECT COUNT(*) FROM file_info fi WHERE fi.folder_id = f.id AND fi.deleted = 0 AND fi.status = 1) AS file_count " +
            "FROM file_folder f " +
            "LEFT JOIN file_permission p ON p.target_type = 2 AND p.target_id = f.id " +
            "WHERE f.parent_id = #{parentId} AND f.deleted = 0 " +
            "AND (f.owner_id = #{userId} OR " +
            "     (p.grantee_type = 1 AND p.grantee_id = #{userId} AND p.can_view = 1) OR " +
            "     (p.grantee_type = 2 AND p.grantee_id = #{userDeptId} AND p.can_view = 1) OR " +
            "     (p.grantee_type = 3 AND p.grantee_id = #{userRoleId} AND p.can_view = 1) OR " +
            "     (p.grantee_type = 4 AND p.can_view = 1)) " +
            "ORDER BY f.sort_no, f.created_at" +
            "</script>")
    List<FileFolder> selectByParentIdWithPermission(@Param("parentId") Long parentId,
                                                    @Param("userId") Long userId,
                                                    @Param("userDeptId") Long userDeptId,
                                                    @Param("userRoleId") Long userRoleId);

    @Select("SELECT f.*, (SELECT COUNT(*) FROM file_info fi WHERE fi.folder_id = f.id AND fi.deleted = 0 AND fi.status = 1) AS file_count " +
            "FROM file_folder f WHERE f.parent_id = #{parentId} AND f.owner_id = #{ownerId} AND f.deleted = 0 ORDER BY f.sort_no, f.created_at")
    List<FileFolder> selectByParentIdAndOwner(@Param("parentId") Long parentId, @Param("ownerId") Long ownerId);

    @Select("SELECT * FROM file_folder WHERE id = #{id} AND deleted = 0")
    FileFolder selectById(Long id);

    @Select("SELECT * FROM file_folder WHERE level_code LIKE CONCAT(#{levelCode}, '%') AND deleted = 0")
    List<FileFolder> selectByLevelCodePrefix(String levelCode);

    /**
     * 共享给我的文件夹（排除已dismiss的）
     */
    @Select("<script>" +
            "SELECT DISTINCT f.*, (SELECT COUNT(*) FROM file_info fi WHERE fi.folder_id = f.id AND fi.deleted = 0 AND fi.status = 1) AS file_count " +
            "FROM file_folder f " +
            "LEFT JOIN file_permission p ON p.target_type = 2 AND p.target_id = f.id " +
            "WHERE f.deleted = 0 AND ((p.grantee_type = 1 AND p.grantee_id = #{oaUserId}) OR " +
            "(p.grantee_type = 2 AND p.grantee_id = #{deptId}) OR p.grantee_type = 4) " +
            "AND f.owner_id != #{localUserId} " +
            "AND f.id NOT IN (SELECT d.target_id FROM file_share_dismiss d WHERE d.user_id = #{localUserId} AND d.target_type = 2) " +
            "ORDER BY f.created_at DESC" +
            "</script>")
    List<FileFolder> selectSharedToUser(@Param("oaUserId") Long oaUserId,
                                        @Param("deptId") Long deptId,
                                        @Param("localUserId") Long localUserId);

    @Select("SELECT f.*, (SELECT COUNT(*) FROM file_info fi WHERE fi.folder_id = f.id AND fi.deleted = 0 AND fi.status = 1) AS file_count " +
            "FROM file_folder f WHERE f.parent_id = #{parentId} AND f.deleted = 0 ORDER BY f.sort_no, f.created_at")
    List<FileFolder> selectSubFolders(@Param("parentId") Long parentId);

    @Select("SELECT f.*, " +
            "(SELECT COUNT(*) FROM file_info fi WHERE fi.deleted = 0 AND fi.status = 2 AND fi.folder_id IN (" +
            "  SELECT sf.id FROM file_folder sf WHERE sf.owner_id = f.owner_id AND sf.deleted = 1 " +
            "  AND (sf.level_code = f.level_code OR sf.level_code LIKE CONCAT(f.level_code, '/%'))" +
            ")) AS file_count " +
            "FROM file_folder f LEFT JOIN file_folder p ON f.parent_id = p.id " +
            "WHERE f.owner_id = #{ownerId} AND f.deleted = 1 AND (f.parent_id = 0 OR p.deleted = 0 OR p.id IS NULL) " +
            "ORDER BY f.updated_at DESC")
    List<FileFolder> selectTrashRoots(@Param("ownerId") Long ownerId);
}
