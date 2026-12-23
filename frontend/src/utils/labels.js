export const SPACE_TYPE_MAP = {
  NORMAL: '普通车位',
  CHARGING: '充电桩车位',
  ACCESSIBLE: '无障碍车位',
  TANDEM: '子母车位'
}

export const SPACE_STATUS_MAP = {
  AVAILABLE: { label: '空闲', type: 'success' },
  OCCUPIED: { label: '已分配', type: 'primary' },
  MAINTENANCE: { label: '维修禁用', type: 'warning' }
}

export const VEHICLE_TYPE_MAP = {
  FUEL: '燃油车',
  EV: '新能源'
}

export const APPLY_TYPE_MAP = {
  NEW_SPACE: '新申请车位',
  CHANGE_VEHICLE: '更换车辆',
  RELEASE_SPACE: '退位申请'
}

export const APPLY_STATUS_MAP = {
  PENDING: { label: '待审批', type: 'warning' },
  APPROVED: { label: '已通过', type: 'success' },
  REJECTED: { label: '已驳回', type: 'danger' },
  CANCELLED: { label: '已撤回', type: 'info' }
}

export const ACTION_TYPE_MAP = {
  ASSIGN: { label: '分配车位', type: 'success' },
  CHANGE_VEHICLE: { label: '更换车辆', type: 'primary' },
  RELEASE: { label: '释放退位', type: 'info' },
  DIRECT_UPDATE: { label: '管理员调整', type: 'warning' },
  STATUS_CHANGE: { label: '状态变更', type: 'danger' }
}

export const LOCATION_TYPE_MAP = {
  UNDERGROUND: '地下',
  GROUND: '地面'
}
