//! JS callback registry for native events (Button clicks, etc.).
//!
//! Kept separate from the runtime so id logic is testable without
//! QuickJS/Android.

use std::collections::HashMap;

/// Stores callbacks by the id sent to the native host.
pub struct CallbackRegistry<T> {
    callbacks: HashMap<i32, T>,
    next_id: i32,
}

impl<T> Default for CallbackRegistry<T> {
    fn default() -> Self {
        Self::new()
    }
}

impl<T> CallbackRegistry<T> {
    pub fn new() -> Self {
        Self {
            callbacks: HashMap::new(),
            next_id: 1,
        }
    }

    /// Register a callback and return its unique id for the native host.
    pub fn register(&mut self, callback: T) -> i32 {
        let id = self.next_id;
        self.next_id += 1;
        self.callbacks.insert(id, callback);
        id
    }

    pub fn get(&self, id: i32) -> Option<&T> {
        self.callbacks.get(&id)
    }

    #[cfg(test)]
    pub fn len(&self) -> usize {
        self.callbacks.len()
    }

    #[cfg(test)]
    pub fn is_empty(&self) -> bool {
        self.callbacks.is_empty()
    }
}

#[cfg(test)]
mod tests {
    use super::CallbackRegistry;

    #[test]
    fn ids_are_unique_and_increasing() {
        let mut registry = CallbackRegistry::new();
        assert!(registry.is_empty());
        let first = registry.register("a");
        let second = registry.register("b");
        assert_ne!(first, second);
        assert!(second > first);
        assert_eq!(registry.len(), 2);
    }

    #[test]
    fn get_returns_registered_callback() {
        let mut registry = CallbackRegistry::new();
        let id = registry.register(42);
        assert_eq!(registry.get(id), Some(&42));
        assert_eq!(registry.get(id + 100), None);
    }
}
