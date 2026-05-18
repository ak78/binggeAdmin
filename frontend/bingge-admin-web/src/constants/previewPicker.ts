import type { InjectionKey, Ref } from 'vue'
import type { PickResult } from '@/composables/useIframeElementPicker'

export interface PreviewPickerApi {
  picking: Ref<boolean>
  startPick: (onPicked: (result: PickResult) => void) => boolean
  stopPick: () => void
  onIframeLoad: () => void
  getDocument: () => Document | null
}

export const PREVIEW_PICKER_KEY: InjectionKey<PreviewPickerApi> = Symbol('previewElementPicker')
