"""Offline checks for exact reviewed-name translation in the release audit."""
import unittest
from unittest.mock import patch

from compare_release import renamed_descriptor, renamed_source_paths


class RenameContract(unittest.TestCase):
    def test_only_exact_symbols_and_generated_nested_names_change(self):
        names={'sample.A':'sample.ImageController','sample.AB':'sample.Album'}
        self.assertEqual('(Lsample/ImageController;[Lsample/Album;)Lsample/ImageController$1;',
                         renamed_descriptor('(Lsample/A;[Lsample/AB;)Lsample/A$1;',names))
        self.assertEqual('Lsample/ABC;',renamed_descriptor('Lsample/ABC;',names))
        self.assertEqual('(IIJ)Z',renamed_descriptor('(IIJ)Z',names))

    def test_only_reviewed_source_paths_change(self):
        rows=[dict(file_before='sample/A.java',file_after='sample/ImageController.java')]
        with patch('compare_release.class_renames',return_value=(rows,{})):
            self.assertEqual({'sample/ImageController.java','other/A.java'},
                             renamed_source_paths({'sample/A.java','other/A.java'}))
            with self.assertRaises(AssertionError):
                renamed_source_paths({'other/A.java'})
            with self.assertRaises(AssertionError):
                renamed_source_paths({'sample/A.java','sample/ImageController.java'})


if __name__=='__main__':
    unittest.main()
