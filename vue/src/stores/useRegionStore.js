import { ref, computed } from 'vue'
import { defineStore } from 'pinia'
import { getCinemaRegions, getCinemaVenues, getCinemaVenue } from '../api/portal/gyCinema'

const STORAGE_KEY = 'gy_region'

function readStorage() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    if (!raw) return {}
    const data = JSON.parse(raw)
    return data && typeof data === 'object' ? data : {}
  } catch (e) {
    return {}
  }
}

function writeStorage(data) {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(data))
  } catch (e) {
    // 忽略隐私模式下的存储异常
  }
}

/**
 * 地区（城市 / 当前门店）状态：全站共享并记忆用户上次选择
 * 影院页、影片详情场次与订单展示都以此为准
 */
export const useRegionStore = defineStore('region', () => {
  const saved = readStorage()
  const regions = ref([])
  const cityCode = ref(saved.cityCode || 'zhengzhou')
  const venueId = ref(saved.venueId || null)
  const venue = ref(saved.venue || null)
  const ready = ref(false)
  const loading = ref(false)
  let initPromise = null

  const city = computed(() => regions.value.find((c) => c.code === cityCode.value) || null)
  const cityName = computed(() => city.value?.name || '郑州')
  const districts = computed(() => city.value?.districts || [])

  function persist() {
    const prev = readStorage()
    const cityVenues = prev.cityVenues && typeof prev.cityVenues === 'object' ? prev.cityVenues : {}
    if (venue.value) cityVenues[cityCode.value] = venue.value.id
    writeStorage({
      cityCode: cityCode.value,
      venueId: venueId.value,
      venue: venue.value,
      cityVenues
    })
  }

  function setCityMeta(code) {
    const hit = regions.value.find((c) => c.code === code)
    if (hit) {
      cityCode.value = hit.code
    } else if (regions.value.length) {
      cityCode.value = regions.value[0].code
    }
  }

  function applyVenue(v) {
    venue.value = v || null
    venueId.value = v?.id || null
    persist()
  }

  /** 加载地区列表（只请求一次） */
  async function loadRegions() {
    if (regions.value.length) return regions.value
    const res = await getCinemaRegions()
    regions.value = res.data || []
    if (!regions.value.some((c) => c.code === cityCode.value)) {
      setCityMeta(regions.value[0]?.code)
    }
    return regions.value
  }

  /** 为当前城市确定门店：优先上次所选 → 该城市第一家在营门店 */
  async function resolveVenue(code = cityCode.value, preferredId = null) {
    const res = await getCinemaVenues({ cityCode: code })
    const list = res.data || []
    const prev = readStorage().cityVenues || {}
    let target = null
    if (preferredId) target = list.find((v) => v.id === preferredId) || null
    if (!target && venue.value && venue.value.cityCode === code) {
      target = list.find((v) => v.id === venue.value.id) || null
    }
    if (!target && prev[code]) target = list.find((v) => v.id === prev[code]) || null
    if (!target) target = list[0] || null
    applyVenue(target)
    return target
  }

  /** 初始化（全站调用，幂等；失败时静默，不阻塞页面） */
  async function init() {
    if (ready.value) return
    if (initPromise) return initPromise
    initPromise = (async () => {
      loading.value = true
      try {
        await loadRegions()
        setCityMeta(cityCode.value)
        // 校验本地保存的门店是否仍属于当前城市，否则按城市重新选择
        if (venue.value && venue.value.cityCode === cityCode.value && venue.value.id) {
          // 刷新门店详情（今日场次/最低票价可能变化）
          try {
            const fresh = await getCinemaVenue(venue.value.id)
            applyVenue(fresh.data)
          } catch (e) {
            await resolveVenue(cityCode.value)
          }
        } else {
          await resolveVenue(cityCode.value)
        }
        ready.value = true
      } catch (e) {
        // 网络异常时保留本地状态，页面可自行重试
      } finally {
        loading.value = false
        initPromise = null
      }
    })()
    return initPromise
  }

  /** 切换城市（自动选中该城市门店） */
  async function selectCity(code) {
    if (!regions.value.length) await loadRegions()
    setCityMeta(code)
    applyVenue(null)
    const target = await resolveVenue(cityCode.value)
    return target
  }

  /** 选择门店（地址） */
  function selectVenue(v) {
    if (!v) return
    applyVenue(v)
  }

  return {
    regions,
    cityCode,
    venueId,
    venue,
    ready,
    loading,
    cityName,
    districts,
    init,
    loadRegions,
    selectCity,
    selectVenue
  }
})
