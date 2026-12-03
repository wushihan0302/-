/*
 Navicat Premium Dump SQL

 Source Server         : demo
 Source Server Type    : MySQL
 Source Server Version : 80030 (8.0.30)
 Source Host           : localhost:3306
 Source Schema         : takeout_auth

 Target Server Type    : MySQL
 Target Server Version : 80030 (8.0.30)
 File Encoding         : 65001

 Date: 01/12/2026 10:10:36
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for employee
-- ----------------------------
DROP TABLE IF EXISTS `employee`;
CREATE TABLE `employee`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '登录账号',
  `password` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '登录密码（BCrypt 哈希，不是明文）',
  `name` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '姓名',
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '手机号',
  `role` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT 'EMPLOYEE' COMMENT '角色：ADMIN 超级管理员 / EMPLOYEE 普通员工',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：1 启用 0 禁用',
  `create_time` datetime NULL DEFAULT NULL,
  `update_time` datetime NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_employee_username`(`username` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 5 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '管理端员工账号' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of employee
-- ----------------------------
INSERT INTO `employee` VALUES (1, 'admin', '$2a$10$sYWRqiynSNyM.w9EYZMxqOBMDKKLMe6hlm5r.rXtT8XOAyH5okdG.', '超级管理员', '13800000000', 'ADMIN', 1, '2026-11-26 00:03:00', '2026-11-26 00:03:00');
INSERT INTO `employee` VALUES (2, 'manager', '$2a$10$sYWRqiynSNyM.w9EYZMxqOBMDKKLMe6hlm5r.rXtT8XOAyH5okdG.', '门店店长', '13800000001', 'EMPLOYEE', 1, '2026-11-26 00:03:00', '2026-11-26 00:03:00');
INSERT INTO `employee` VALUES (3, 'disabled', '$2a$10$sYWRqiynSNyM.w9EYZMxqOBMDKKLMe6hlm5r.rXtT8XOAyH5okdG.', '已停用账号', '13800000009', 'EMPLOYEE', 0, '2026-11-26 00:03:00', '2026-11-26 00:03:00');
INSERT INTO `employee` VALUES (4, 'wangwu', '$2a$10$6h0uif1Y3qYl4K6bZ3JtO.JEq3wCMvGTdWnaJneuwYs7B9Ow29d7G', '王五', '13800000002', 'EMPLOYEE', 1, '2026-11-26 00:04:06', '2026-11-26 00:04:06');

-- ----------------------------
-- Table structure for user
-- ----------------------------
DROP TABLE IF EXISTS `user`;
CREATE TABLE `user`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '手机号',
  `name` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '昵称',
  `avatar` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '头像',
  `create_time` datetime NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_user_phone`(`phone` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 2 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of user
-- ----------------------------
INSERT INTO `user` VALUES (1, '13800001111', '食光用户1111', NULL, '2026-11-26 00:03:17');

SET FOREIGN_KEY_CHECKS = 1;
