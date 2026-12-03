import os
import numpy as np
import nibabel as nib
from PIL import Image
from sklearn.model_selection import train_test_split

# =====================👉适配你当前目录！！====================
# 原始数据集文件夹（项目下【数据集】文件夹）
RAW_DATA_DIR = r"./数据集"
# 切片输出文件夹，生成在项目根目录
OUTPUT_ROOT = r"./BraTS2D_slice"
# ============================================================

train_img_dir = os.path.join(OUTPUT_ROOT, "train", "images")
train_mask_dir = os.path.join(OUTPUT_ROOT, "train", "masks")
val_img_dir = os.path.join(OUTPUT_ROOT, "val", "images")
val_mask_dir = os.path.join(OUTPUT_ROOT, "val", "masks")
test_img_dir = os.path.join(OUTPUT_ROOT, "test", "images")
test_mask_dir = os.path.join(OUTPUT_ROOT, "test", "masks")

# 自动创建文件夹
for folder in [train_img_dir,train_mask_dir,val_img_dir,val_mask_dir,test_img_dir,test_mask_dir]:
    os.makedirs(folder, exist_ok=True)

# 获取所有病例文件夹
case_list = [name for name in os.listdir(RAW_DATA_DIR)
             if os.path.isdir(os.path.join(RAW_DATA_DIR,name))
             and name.startswith("BraTS2021_")]

if len(case_list) == 0:
    raise FileNotFoundError("【数据集】文件夹内没有找到以BraTS2021_开头的病例文件夹，请检查！")

# 划分数据集70%/15%/15%
train_cases, temp_cases = train_test_split(case_list, test_size=0.3, random_state=42)
val_cases, test_cases = train_test_split(temp_cases, test_size=0.5, random_state=42)


def slice_save(case_id_list, img_save_path, mask_save_path, modality="flair"):
    for case in case_id_list:
        case_path = os.path.join(RAW_DATA_DIR, case)
        img_file = os.path.join(case_path,f"{case}_{modality}.nii.gz")
        seg_file = os.path.join(case_path,f"{case}_seg.nii.gz")

        img_nii = nib.load(img_file)
        seg_nii = nib.load(seg_file)

        image = img_nii.get_fdata()
        label = seg_nii.get_fdata()

        z_total = image.shape[-1]
        for z in range(z_total):
            img_slice = image[:,:,z]
            mask_slice = label[:,:,z]
            #跳过全黑空白切片
            if np.max(img_slice) < 1e-6:
                continue
            #图像归一化到0‑255
            img_slice = (img_slice - np.min(img_slice)) / (np.max(img_slice)-np.min(img_slice)+1e-8)*255
            img_slice = img_slice.astype(np.uint8)

            img_pic = Image.fromarray(img_slice)
            mask_pic = Image.fromarray(mask_slice.astype(np.uint8))

            save_name = f"{case}_z{z:03d}.png"
            img_pic.save(os.path.join(img_save_path, save_name))
            mask_pic.save(os.path.join(mask_save_path, save_name))


print("===开始生成训练切片===")
slice_save(train_cases, train_img_dir, train_mask_dir)
print("===开始生成验证切片===")
slice_save(val_cases, val_img_dir, val_mask_dir)
print("===开始生成测试切片===")
slice_save(test_cases, test_img_dir, test_mask_dir)
print("✅全部切片生成完成！")
