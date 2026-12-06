// Задаёт общие стили взаимодействия для элементов командного интерфейса.

import OriDesign
import SwiftUI

enum MacTeamStyle {
    static var sidebar: Color { OriColor.dynamic(.init(light: 0xF7F7_F5FF, dark: 0x1717_17FF)) }
    static var settingsCanvas: Color { OriColor.dynamic(.init(light: 0xF2F2_F7FF, dark: 0x1111_11FF)) }
    static var panel: Color { OriColor.dynamic(.init(light: 0xFFFF_FFFF, dark: 0x2222_22FF)) }
    static var field: Color { OriColor.dynamic(.init(light: 0xF1F1_EFFF, dark: 0x2929_29FF)) }
}

struct MacTeamNavigationButton<Label: View>: View {
    var selected = false
    let action: () -> Void
    @ViewBuilder let label: Label
    @FocusState private var focused: Bool
    @Environment(\.macSidebarTracksHover) private var tracksHover
    @Environment(\.macTeamPressState) private var pressState

    var body: some View {
        Button {
            if let pressState { pressState.activate(action) }
            else { action() }
        } label: {
            label
                .foregroundStyle(WorkspaceStyle.ink)
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.horizontal, 12).padding(.vertical, 10)
                .background(
                    WorkspaceStyle.ink.opacity(selected ? 0.08 : 0),
                    in: RoundedRectangle(cornerRadius: 14, style: .continuous)
                )
                .contentShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
        }
        .buttonStyle(tracksHover ? OriPlainButtonStyle(showsHover: false) : OriPlainButtonStyle(hoverIn: RoundedRectangle(cornerRadius: 14)))
        .macSidebarHoverTarget()
        .focused($focused).focusEffectDisabled()
        .overlay {
            RoundedRectangle(cornerRadius: 14, style: .continuous)
                .strokeBorder(WorkspaceStyle.ink.opacity(focused ? 0.45 : 0), lineWidth: 1)
        }
        .kAnimation(KMotion.standard, value: selected)
        .kAnimation(KMotion.quick, value: focused)
        .accessibilityAddTraits(selected ? [.isSelected] : [])
    }
}

struct MacTeamTextFieldStyle: TextFieldStyle {
    // Формирует `_body` для показа на экране.
    func _body(configuration: TextField<Self._Label>) -> some View {
        configuration.textFieldStyle(OriTextFieldStyle())
    }
}

struct MacTeamSwitchStyle: ToggleStyle {
    var showsLabel = true
    // Формирует представление `MacTeamSwitchStyle` из содержимого и состояния элемента управления.
    func makeBody(configuration: Configuration) -> some View {
        Toggle(isOn: configuration.$isOn) { configuration.label }
            .toggleStyle(OriToggleStyle(showsLabel: showsLabel))
    }
}

struct MacTeamCheckboxStyle: ToggleStyle {
    // Формирует представление `MacTeamCheckboxStyle` из содержимого и состояния элемента
    // управления.
    func makeBody(configuration: Configuration) -> some View {
        Button {
            configuration.isOn.toggle()
        } label: {
            HStack(spacing: 10) {
                RoundedRectangle(cornerRadius: 5, style: .continuous)
                    .fill(configuration.isOn ? OriColor.inverse : MacTeamStyle.field)
                    .frame(width: 20, height: 20)
                    .overlay {
                        RoundedRectangle(cornerRadius: 5, style: .continuous)
                            .strokeBorder(WorkspaceStyle.ink.opacity(configuration.isOn ? 0 : 0.2))
                    }
                    .overlay {
                        OriIcon(.check, size: OriIconSize.inline)
                            .foregroundStyle(OriColor.onInverse).opacity(configuration.isOn ? 1 : 0)
                    }
                configuration.label
            }.frame(maxWidth: .infinity, alignment: .leading).contentShape(Rectangle())
        }.buttonStyle(OriPlainButtonStyle())
            .kAnimation(KMotion.quick, value: configuration.isOn)
            .accessibilityValue(configuration.isOn ? "Выбрано" : "Не выбрано")
            .accessibilityAddTraits(configuration.isOn ? [.isSelected] : [])
    }
}

extension View {
    // Формирует `teamControls` для показа на экране.
    func teamControls() -> some View {
        self.tint(OriColor.inverse)
            .textFieldStyle(MacTeamTextFieldStyle())
            .toggleStyle(MacTeamSwitchStyle())
            .disclosureGroupStyle(OriDisclosureStyle()).progressViewStyle(OriProgressStyle())
            .buttonStyle(WorkspaceButtonStyle(.secondary))
    }
}
