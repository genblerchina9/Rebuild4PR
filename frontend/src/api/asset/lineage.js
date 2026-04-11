import request from '@/utils/request'

export function getLineageTree(assetType, assetId) {
  return request({ url: `/asset/lineage/${assetType}/${assetId}/tree`, method: 'get' })
}
