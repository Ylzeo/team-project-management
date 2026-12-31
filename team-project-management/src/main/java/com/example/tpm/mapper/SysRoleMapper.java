package com.example.tpm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.tpm.entity.SysRole;
import com.example.tpm.vo.AdminRoleVO;
import com.example.tpm.vo.UserRoleCode;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysRoleMapper extends BaseMapper<SysRole> {

    @Select("""
            SELECT r.role_code
            FROM sys_role r
            INNER JOIN sys_user_role ur ON ur.role_id = r.id
            WHERE ur.user_id = #{userId}
            """)
    List<String> selectRoleCodesByUserId(@Param("userId") Long userId);

    @Select("""
            <script>
            SELECT ur.user_id AS userId, r.role_code AS roleCode
            FROM sys_role r
            INNER JOIN sys_user_role ur ON ur.role_id = r.id
            WHERE ur.user_id IN
            <foreach collection="userIds" item="id" open="(" separator="," close=")">#{id}</foreach>
            </script>
            """)
    List<UserRoleCode> selectRoleCodesByUserIds(@Param("userIds") List<Long> userIds);

    @Select("""
            SELECT COUNT(*)
            FROM sys_user u
            INNER JOIN sys_user_role ur ON ur.user_id = u.id
            INNER JOIN sys_role r ON r.id = ur.role_id
            WHERE r.role_code = 'ADMIN' AND u.status = 1 AND u.deleted = 0
            """)
    long countEnabledAdmins();

    @Select("""
            SELECT r.id            AS id,
                   r.role_code     AS roleCode,
                   r.role_name     AS roleName,
                   r.description   AS description,
                   COUNT(ur.id)    AS userCount
            FROM sys_role r
            LEFT JOIN sys_user_role ur ON ur.role_id = r.id
            GROUP BY r.id, r.role_code, r.role_name, r.description
            ORDER BY r.id
            """)
    List<AdminRoleVO> selectRoleSummaries();
}
