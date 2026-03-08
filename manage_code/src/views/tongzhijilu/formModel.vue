<template>
	<el-dialog :title="title" v-model="visible" width="800px">
		<el-form :model="form" label-width="120px" :disabled="type=='info'">
			<el-form-item label="预约编号">
				<el-input v-model="form.yuyuebianhao" placeholder="预约编号"></el-input>
			</el-form-item>
			<el-form-item label="医生账号">
				<el-input v-model="form.yishengzhanghao" placeholder="医生账号"></el-input>
			</el-form-item>
			<el-form-item label="医生姓名">
				<el-input v-model="form.yishengxingming" placeholder="医生姓名"></el-input>
			</el-form-item>
			<el-form-item label="用户账号">
				<el-input v-model="form.zhanghao" placeholder="用户账号"></el-input>
			</el-form-item>
			<el-form-item label="用户姓名">
				<el-input v-model="form.xingming" placeholder="用户姓名"></el-input>
			</el-form-item>
			<el-form-item label="手机">
				<el-input v-model="form.shouji" placeholder="手机"></el-input>
			</el-form-item>
			<el-form-item label="就诊时间">
				<el-date-picker v-model="form.jiuzhenshijian" type="datetime" placeholder="就诊时间" value-format="yyyy-MM-dd HH:mm:ss"></el-date-picker>
			</el-form-item>
			<el-form-item label="通知类型">
				<el-select v-model="form.tongzhileixing" placeholder="通知类型">
					<el-option label="预约成功通知" value="1"></el-option>
					<el-option label="就诊前一天提醒" value="2"></el-option>
					<el-option label="就诊当天提醒" value="3"></el-option>
				</el-select>
			</el-form-item>
			<el-form-item label="通知内容">
				<el-input v-model="form.tongzhineirong" type="textarea" :rows="4" placeholder="通知内容"></el-input>
			</el-form-item>
			<el-form-item label="发送状态">
				<el-select v-model="form.fasongzhuangtai" placeholder="发送状态">
					<el-option label="待发送" value="0"></el-option>
					<el-option label="发送成功" value="1"></el-option>
					<el-option label="发送失败" value="2"></el-option>
				</el-select>
			</el-form-item>
			<el-form-item label="发送时间">
				<el-date-picker v-model="form.fasongshijian" type="datetime" placeholder="发送时间" value-format="yyyy-MM-dd HH:mm:ss"></el-date-picker>
			</el-form-item>
			<el-form-item label="接收状态">
				<el-select v-model="form.jieshouzhuangtai" placeholder="接收状态">
					<el-option label="未接收" value="0"></el-option>
					<el-option label="已接收" value="1"></el-option>
					<el-option label="已读" value="2"></el-option>
				</el-select>
			</el-form-item>
			<el-form-item label="接收时间">
				<el-date-picker v-model="form.jieshoushijian" type="datetime" placeholder="接收时间" value-format="yyyy-MM-dd HH:mm:ss"></el-date-picker>
			</el-form-item>
			<el-form-item label="重试次数">
				<el-input-number v-model="form.chongshicishu" :min="0"></el-input-number>
			</el-form-item>
			<el-form-item label="失败原因">
				<el-input v-model="form.shibaiyuanyin" type="textarea" :rows="2" placeholder="失败原因"></el-input>
			</el-form-item>
			<el-form-item label="备注">
				<el-input v-model="form.beizhu" type="textarea" :rows="2" placeholder="备注"></el-input>
			</el-form-item>
		</el-form>
		<div slot="footer" class="dialog-footer">
			<el-button @click="visible = false">关闭</el-button>
			<el-button type="primary" @click="saveClick" v-if="type!='info'">保存</el-button>
		</div>
	</el-dialog>
</template>

<script setup>
import { ref, getCurrentInstance } from 'vue'

const context = getCurrentInstance()?.appContext.config.globalProperties;
const visible = ref(false)
const title = ref('')
const type = ref('')
const form = ref({})
const tableName = 'tongzhijilu'

const init = (id = null, formType = 'add') => {
	visible.value = true
	type.value = formType
	if (formType == 'add') {
		title.value = '新增通知记录'
		form.value = {
			chongshicishu: 0,
			fasongzhuangtai: '0',
			jieshouzhuangtai: '0'
		}
	} else if (formType == 'edit') {
		title.value = '修改通知记录'
		getInfo(id)
	} else if (formType == 'info') {
		title.value = '查看通知记录'
		getInfo(id)
	}
}

const getInfo = (id) => {
	context.$http({
		url: `${tableName}/info/${id}`,
		method: 'get'
	}).then(res => {
		form.value = res.data.data
	})
}

const saveClick = () => {
	if (type.value == 'add') {
		context.$http({
			url: `${tableName}/save`,
			method: 'post',
			data: form.value
		}).then(res => {
			if (res.data.code == 0) {
				context?.$toolUtil.message('保存成功', 'success')
				visible.value = false
				emit('formModelChange')
			} else {
				context?.$toolUtil.message(res.data.msg, 'error')
			}
		})
	} else if (type.value == 'edit') {
		context.$http({
			url: `${tableName}/update`,
			method: 'post',
			data: form.value
		}).then(res => {
			if (res.data.code == 0) {
				context?.$toolUtil.message('修改成功', 'success')
				visible.value = false
				emit('formModelChange')
			} else {
				context?.$toolUtil.message(res.data.msg, 'error')
			}
		})
	}
}

const emit = defineEmits(['formModelChange'])

defineExpose({
	init
})
</script>

<style scoped>
.dialog-footer {
	display: flex;
	justify-content: flex-end;
	gap: 10px;
}
</style>
