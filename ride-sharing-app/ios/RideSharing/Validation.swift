import Foundation

// Each check returns an error message, or nil when the value is fine.
enum Validation {
    static func wholeNumber(_ text: String, label: String = "ID") -> String? {
        let trimmed = text.trimmingCharacters(in: .whitespaces)
        if trimmed.isEmpty { return "\(label) is required." }
        guard let value = Int(trimmed), value > 0 else { return "\(label) must be a whole number." }
        return nil
    }

    static func text(_ text: String, label: String) -> String? {
        let trimmed = text.trimmingCharacters(in: .whitespaces)
        if trimmed.isEmpty { return "\(label) is required." }
        if trimmed.contains(",") { return "\(label) must not contain commas." }
        return nil
    }

    static func email(_ text: String) -> String? {
        let trimmed = text.trimmingCharacters(in: .whitespaces)
        if trimmed.isEmpty { return "Email is required." }
        if trimmed.contains(",") { return "Email must not contain commas." }
        let pattern = #"^[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}$"#
        if trimmed.range(of: pattern, options: .regularExpression) == nil {
            return "Enter a valid email address."
        }
        return nil
    }

    static func phone(_ text: String) -> String? {
        let trimmed = text.trimmingCharacters(in: .whitespaces)
        let allDigits = trimmed.allSatisfy { $0.isASCII && $0.isNumber }
        if trimmed.count != 10 || !allDigits { return "Phone must be exactly 10 digits." }
        return nil
    }

    static func plate(_ text: String) -> String? {
        let pattern = #"^[A-Z]{3}[0-9]{4}$"#
        if text.range(of: pattern, options: .regularExpression) == nil {
            return "Plate must be 3 uppercase letters followed by 4 digits."
        }
        return nil
    }

    // Only show an error once the field has some input.
    static func shown(_ error: String?, for text: String) -> String? {
        text.isEmpty ? nil : error
    }
}
